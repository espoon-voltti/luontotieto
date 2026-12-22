// SPDX-FileCopyrightText: 2023-2024 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto.reader

import fi.espoo.luontotieto.domain.PaikkaTietoEnum
import fi.espoo.paikkatieto.domain.Column
import fi.espoo.paikkatieto.domain.FeatureRules
import fi.espoo.paikkatieto.domain.TableDefinition
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlin.reflect.full.isSubclassOf
import mu.KotlinLogging
import org.geotools.api.data.SimpleFeatureReader
import org.geotools.api.feature.simple.SimpleFeature
import org.geotools.geopkg.GeoPackage
import org.locationtech.jts.geom.Geometry

private val logger = KotlinLogging.logger {}

class GpkgReaderException(msg: String) : IOException(msg)

enum class GpkgValidationErrorReason {
    IS_NULL,
    WRONG_TYPE,
    INVALID_VALUE,
    INVALID_GEOMETRY,
    OVERLAPPING_GEOMETRY,
    MISSING_INDICATOR,
    UNEXPECTED_INDICATOR,
    AMBIGUOUS_ASSESSMENT_TYPE,
}

data class GpkgValidationError(
    val id: String,
    val column: String,
    val value: Any?,
    val reason: GpkgValidationErrorReason,
)

data class GpkgFeature(
    val id: String,
    val columns: Map<String, Any?>,
    val errors: List<GpkgValidationError>,
) {
    fun isValid() = errors.isEmpty()
}

fun findValidationErrors(
    reader: GpkgReader,
    featureRules: FeatureRules? = null,
): List<GpkgValidationError> {
    val tableDefinition = reader.tableDefinition
    fun errorsOf(feature: GpkgFeature) =
        feature.errors +
            (featureRules?.takeIf { feature.isValid() }?.validate(feature) ?: emptyList())

    if (tableDefinition.overlappingGeometriesAllowed) {
        return reader.asSequence().flatMap { errorsOf(it) }.toList()
    }

    val geometryColumn = tableDefinition.columns.first { it.kClass.isSubclassOf(Geometry::class) }
    val featureErrors = mutableListOf<GpkgValidationError>()
    val geometries = mutableListOf<IdentifiedGeometry>()
    for (feature in reader) {
        featureErrors += errorsOf(feature)
        val geometry = feature.columns[geometryColumn.name]
        if (geometryColumn.kClass.isInstance(geometry)) {
            geometries += IdentifiedGeometry(feature.id, geometry as Geometry)
        }
    }
    val (validGeometries, invalidGeometries) = geometries.partition { it.geometry.isValid }

    return featureErrors +
        invalidGeometries.map { (id, _) ->
            GpkgValidationError(
                id = id,
                column = geometryColumn.name,
                value = null,
                reason = GpkgValidationErrorReason.INVALID_GEOMETRY,
            )
        } +
        findOverlappingGeometries(validGeometries).map { (id, overlappingId) ->
            GpkgValidationError(
                id = id,
                column = geometryColumn.name,
                value = overlappingId,
                reason = GpkgValidationErrorReason.OVERLAPPING_GEOMETRY,
            )
        }
}

class GpkgReader(
    private val file: File,
    val tableDefinition: TableDefinition,
    private val validEnums: List<PaikkaTietoEnum>,
) : Iterator<GpkgFeature>, Closeable {
    private lateinit var gpkg: GeoPackage
    private var reader: SimpleFeatureReader
    private val valuesByCodeByValueList =
        validEnums
            .groupBy { it.name }
            .mapValues { (_, values) -> values.associate { it.code to it.value } }
    private val allowedValuesByValueList = valuesByCodeByValueList.mapValues { (_, valuesByCode) ->
        valuesByCode.values.toSet()
    }

    init {
        try {
            gpkg = GeoPackage(file)
            val featureEntry =
                gpkg.features().firstOrNull()
                    ?: throw GpkgReaderException("Unable to find feature table ${file.name}")
            logger.debug("Found feature table ${featureEntry.tableName} in file ${file.name}")
            reader = gpkg.reader(featureEntry, null, null)
        } catch (e: IOException) {
            try {
                gpkg.close()
            } catch (e: IOException) {
                logger.error("Unable to close GeoPackage", e)
            }
            throw e
        }
    }

    fun isValid(): Boolean = this.asSequence().all { it.isValid() }

    override fun hasNext(): Boolean = reader.hasNext()

    override fun next(): GpkgFeature {
        val gpkgFeature = reader.next()
        val columns =
            tableDefinition.columns.associate { column ->
                val isGeometryColumn = column.kClass.isSubclassOf(Geometry::class)
                if (isGeometryColumn) {
                    val geom = gpkgFeature.getAttribute(column.name) ?: gpkgFeature.defaultGeometry
                    Pair(column.name, geom)
                } else {
                    Pair(
                        column.name,
                        getAttribute(column.name, gpkgFeature, valuesByCodeOf(column)),
                    )
                }
            }

        val errors =
            tableDefinition.columns.mapNotNull { column ->
                val isGeometryColumn = column.kClass.isSubclassOf(Geometry::class)
                val attr =
                    if (isGeometryColumn) {
                        gpkgFeature.getAttribute(column.name) ?: gpkgFeature.defaultGeometry
                    } else {
                        getAttribute(column.name, gpkgFeature, valuesByCodeOf(column))
                    }

                column.validate(
                    gpkgFeature.id,
                    attr,
                    allowedValuesByValueList[column.valueListName] ?: emptySet(),
                )
            }

        return GpkgFeature(id = gpkgFeature.id, columns = columns, errors = errors)
    }

    private fun valuesByCodeOf(column: Column): Map<Int, String> =
        valuesByCodeByValueList[column.valueListName] ?: emptyMap()

    private fun getAttribute(
        column: String,
        gpkgFeature: SimpleFeature,
        valuesByCode: Map<Int, String>,
    ): Any? =
        gpkgFeature.getAttribute(column).let { attribute ->
            if (attribute is Int) {
                valuesByCode[attribute] ?: attribute
            } else {
                attribute
            }
        }
            ?: gpkgFeature.getAttribute(column.uppercase())
            ?: gpkgFeature.getAttribute(
                column.lowercase().replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }
            )

    override fun close() {
        try {
            reader.close()
            logger.debug("Closed SimpleFeatureReader file {}", file.name)
        } catch (e: IOException) {
            logger.error("Unable to close SimpleFeatureReader", e)
        }
        try {
            gpkg.close()
        } catch (e: IOException) {
            logger.error("Unable to close GeoPackage", e)
        }
    }
}
