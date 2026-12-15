// SPDX-FileCopyrightText: 2023-2024 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto.writer

import fi.espoo.paikkatieto.domain.CodedValue
import fi.espoo.paikkatieto.domain.Column
import fi.espoo.paikkatieto.domain.TableDefinition
import java.nio.file.Path
import kotlin.io.path.createTempFile
import mu.KotlinLogging
import org.geotools.api.data.DataStore
import org.geotools.api.data.DataStoreFinder
import org.geotools.feature.simple.SimpleFeatureTypeBuilder
import org.geotools.geopkg.DataColumn
import org.geotools.geopkg.DataColumnConstraint
import org.geotools.geopkg.GeoPackage
import org.geotools.geopkg.GeoPkgDataStoreFactory

private val logger = KotlinLogging.logger {}

object GpkgWriter {
    fun write(
        tableDefinition: TableDefinition,
        getCodedValues: ((column: Column) -> List<CodedValue>?),
    ): Path? {
        var dataStore: DataStore? = null
        var path: Path? = null
        try {
            path = createTempFile("template-", ".gpkg")
            val dataStoreParams =
                mapOf(
                    GeoPkgDataStoreFactory.DBTYPE.key to GeoPkgDataStoreFactory.DBTYPE.sample,
                    GeoPkgDataStoreFactory.DATABASE.key to path.toString(),
                )

            dataStore = DataStoreFinder.getDataStore(dataStoreParams)

            val builder =
                SimpleFeatureTypeBuilder().apply {
                    name = tableDefinition.layerName
                    setSRS("EPSG:3879")
                }

            /**
             * Filter out viite columns since it should not be generated to the template files Viite
             * column is normally populated from the report name, but added to column definitions to
             * import existing data with old report names
             */
            val addableColumns =
                tableDefinition.columns.filter { column -> column.name !== "viite" }
            for (column in addableColumns) {
                val codedValues = column.valueListName?.let { getCodedValues(column) }
                builder.nillable(column.isNullable)
                when {
                    codedValues == null -> builder.add(column.name, column.kClass.java)

                    codedValues.areCodedByPosition() -> {
                        builder.options(codedValues.map { it.label })
                        builder.add(column.name, column.kClass.java)
                    }

                    else -> {
                        builder.userData(
                            GeoPackage.DATA_COLUMN,
                            codedValueDataColumn(tableDefinition, column, codedValues),
                        )
                        builder.add(column.name, Int::class.javaObjectType)
                    }
                }
            }

            val featureType = builder.buildFeatureType()

            dataStore.createSchema(featureType)
        } catch (e: Exception) {
            logger.error("Unable to write .gkpg template", e)
        } finally {
            dataStore?.dispose()
        }
        return path
    }

    private fun List<CodedValue>.areCodedByPosition(): Boolean = map { it.code } == indices.toList()

    private fun codedValueDataColumn(
        tableDefinition: TableDefinition,
        column: Column,
        codedValues: List<CodedValue>,
    ) =
        DataColumn().apply {
            columnName = column.name
            name = "${tableDefinition.layerName}:${column.name}"
            constraint =
                DataColumnConstraint.Enum(
                    "${tableDefinition.layerName}_${column.name}_enum",
                    codedValues.associate { it.code.toString() to it.label },
                )
        }
}
