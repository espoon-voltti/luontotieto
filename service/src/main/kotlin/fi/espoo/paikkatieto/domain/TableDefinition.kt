// SPDX-FileCopyrightText: 2023-2024 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto.domain

import fi.espoo.luontotieto.domain.Order
import fi.espoo.luontotieto.domain.Report
import fi.espoo.paikkatieto.reader.GpkgFeature
import fi.espoo.paikkatieto.reader.GpkgValidationError
import fi.espoo.paikkatieto.reader.GpkgValidationErrorReason
import java.sql.Date
import java.util.UUID
import kotlin.reflect.KClass
import kotlin.reflect.full.isSubclassOf
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.geom.LineString
import org.locationtech.jts.geom.Point
import org.locationtech.jts.geom.Polygon
import org.locationtech.jts.io.WKBWriter

data class Column(
    val name: String,
    val kClass: KClass<out Any>,
    val isNullable: Boolean = false,
    val sqlType: String? = null,
    val valueListTable: String? = null,
) {
    val valueListName: String? = sqlType ?: valueListTable

    fun validate(
        id: String,
        value: Any?,
        allowedValues: List<String> = emptyList(),
    ): GpkgValidationError? =
        when {
            value == null && !isNullable ->
                GpkgValidationError(
                    id = id,
                    column = name,
                    value = null,
                    reason = GpkgValidationErrorReason.IS_NULL,
                )

            value != null &&
                (!value::class.isSubclassOf(kClass) && value::class != kClass::class) -> {
                val errorValue =
                    if (kClass.isSubclassOf(Geometry::class)) {
                        kClass.simpleName
                    } else {
                        value
                    }

                GpkgValidationError(
                    id = id,
                    column = name,
                    value = errorValue,
                    reason = GpkgValidationErrorReason.WRONG_TYPE,
                )
            }

            value != null && allowedValues.isNotEmpty() && !allowedValues.contains(value) -> {
                GpkgValidationError(
                    id = id,
                    column = name,
                    value = value,
                    reason = GpkgValidationErrorReason.INVALID_VALUE,
                )
            }

            else -> null
        }
}

enum class TableDefinition(
    val layerName: String,
    val sqlInsertStatement: String,
    val columns: List<Column>,
    val overlappingGeometriesAllowed: Boolean = true,
    val getFeatureRules: ((Handle) -> FeatureRules)? = null,
) {
    ALUERAJAUS_LUONTOSELVITYSTILAUS(
        layerName = "aluerajaus_luontoselvitystilaus",
        sqlInsertStatement = SQL_INSERT_ALUERAJAUS_LUONTOSELVITYSTILAUS,
        columns = listOf(Column(name = "geom", kClass = Polygon::class)),
    ),
    ALUERAJAUS_LUONTOSELVITYS(
        layerName = "aluerajaus_luontoselvitys",
        sqlInsertStatement = SQL_INSERT_ALUERAJAUS_LUONTOSELVITYS,
        columns = listOf(Column(name = "geom", kClass = Polygon::class)),
    ),
    LIITO_ORAVA_PISTEET(
        layerName = "liito_orava_pisteet",
        sqlInsertStatement = SQL_INSERT_LIITO_ORAVA_PISTEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Point::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "puulaji", kClass = String::class),
                Column(name = "halkaisija", kClass = Int::class),
                Column(name = "papanamaara", kClass = Int::class),
                Column(name = "pesa", kClass = Boolean::class),
                Column(
                    name = "pesatyyppi",
                    kClass = String::class,
                    sqlType = "liito_orava_pesatyyppi",
                ),
                Column(name = "pesankorkeus", kClass = Int::class),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "kunta", kClass = Int::class, isNullable = true),
                Column(
                    name = "tarkkuus",
                    kClass = String::class,
                    sqlType = "luontotieto_mittaustyyppi",
                ),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    LIITO_ORAVA_ALUEET(
        layerName = "liito_orava_alueet",
        sqlInsertStatement = SQL_INSERT_LIITO_ORAVA_ALUEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(
                    name = "aluetyyppi",
                    kClass = String::class,
                    sqlType = "liito_orava_aluetyyppi",
                ),
                Column(name = "aluekuvaus", kClass = String::class, isNullable = true),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "kunta", kClass = Int::class, isNullable = true),
                Column(
                    name = "tarkkuus",
                    kClass = String::class,
                    sqlType = "luontotieto_mittaustyyppi",
                ),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    LIITO_ORAVA_YHTEYSVIIVAT(
        layerName = "liito_orava_yhteysviivat",
        sqlInsertStatement = SQL_INSERT_LIITO_ORAVA_YHTEYSVIIVAT,
        columns =
            listOf(
                Column(name = "geom", kClass = LineString::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(
                    name = "laatu",
                    kClass = String::class,
                    sqlType = "liito_orava_yhteyden_laatu",
                ),
                Column(
                    name = "luokka",
                    kClass = String::class,
                    isNullable = true,
                    sqlType = "liito_orava_yhteyden_luokka",
                ),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "kunta", kClass = Int::class, isNullable = true),
                Column(
                    name = "tarkkuus",
                    kClass = String::class,
                    sqlType = "luontotieto_mittaustyyppi",
                ),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    MUUT_HUOMIOITAVAT_LAJIT_PISTEET(
        layerName = "muut_huomioitavat_lajit_pisteet",
        sqlInsertStatement = SQL_INSERT_MUUT_HUOMIOITAVAT_LAJIT_PISTEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Point::class),
                Column(name = "pvm", kClass = Date::class),
                Column(
                    name = "elioryhma",
                    kClass = String::class,
                    sqlType = "muut_huomioitavat_lajit_elioryhma",
                ),
                Column(name = "tieteellinen_nimi", kClass = String::class),
                Column(name = "suomenkielinen_nimi", kClass = String::class),
                Column(name = "IUCN_luokka", kClass = String::class, sqlType = "IUCN_luokka_lajit"),
                Column(name = "direktiivi", kClass = String::class),
                Column(name = "paikan_nimi", kClass = String::class, isNullable = true),
                Column(name = "havaintopaikan_kuvaus", kClass = String::class, isNullable = true),
                Column(name = "koordinaatti_tarkkuus", kClass = Double::class, isNullable = true),
                Column(
                    name = "tarkkuus",
                    kClass = String::class,
                    sqlType = "luontotieto_mittaustyyppi",
                ),
                Column(name = "yksilo_maara", kClass = Int::class),
                Column(name = "yksikko", kClass = String::class, isNullable = true),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    MUUT_HUOMIOITAVAT_LAJIT_VIIVAT(
        layerName = "muut_huomioitavat_lajit_viivat",
        sqlInsertStatement = SQL_INSERT_MUUT_HUOMIOITAVAT_LAJIT_VIIVAT,
        columns =
            listOf(
                Column(name = "geom", kClass = LineString::class),
                Column(name = "pvm", kClass = Date::class),
                Column(
                    name = "elioryhma",
                    kClass = String::class,
                    sqlType = "muut_huomioitavat_lajit_elioryhma",
                ),
                Column(name = "tieteellinen_nimi", kClass = String::class),
                Column(name = "suomenkielinen_nimi", kClass = String::class),
                Column(name = "IUCN_luokka", kClass = String::class, sqlType = "IUCN_luokka_lajit"),
                Column(name = "direktiivi", kClass = String::class),
                Column(name = "havaintopaikan_kuvaus", kClass = String::class, isNullable = true),
                Column(name = "laji_luokitus", kClass = String::class),
                // Do not write pituus to DB. Keep it only in the template.
                Column(name = "pituus", kClass = Double::class, isNullable = true),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    MUUT_HUOMIOITAVAT_LAJIT_ALUEET(
        layerName = "muut_huomioitavat_lajit_alueet",
        sqlInsertStatement = SQL_INSERT_MUUT_HUOMIOITAVAT_LAJIT_ALUEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "pvm", kClass = Date::class),
                Column(
                    name = "elioryhma",
                    kClass = String::class,
                    sqlType = "muut_huomioitavat_lajit_elioryhma",
                ),
                Column(name = "tieteellinen_nimi", kClass = String::class),
                Column(name = "suomenkielinen_nimi", kClass = String::class),
                Column(name = "IUCN_luokka", kClass = String::class, sqlType = "IUCN_luokka_lajit"),
                Column(name = "direktiivi", kClass = String::class),
                Column(name = "havaintopaikan_kuvaus", kClass = String::class, isNullable = true),
                Column(name = "laji_luokitus", kClass = String::class),
                Column(name = "yksilo_maara", kClass = Int::class, isNullable = true),
                Column(name = "yksikko", kClass = String::class, isNullable = true),
                // Do not write pinta_ala to DB. Keep it only in the template.
                Column(name = "pinta_ala", kClass = Double::class, isNullable = true),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    LEPAKKO_VIIVAT(
        layerName = "lepakko_viivat",
        sqlInsertStatement = SQL_INSERT_LEPAKKO_VIIVAT,
        columns =
            listOf(
                Column(name = "geom", kClass = LineString::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "kuvaus", kClass = String::class),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    LEPAKKO_ALUEET(
        layerName = "lepakko_alueet",
        sqlInsertStatement = SQL_INSERT_LEPAKKO_ALUEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "luokka", kClass = String::class, sqlType = "lepakko_luokka"),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    LUMO_ALUEET(
        layerName = "lumo_alueet",
        sqlInsertStatement = SQL_INSERT_LUMO_ALUEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "nimi", kClass = String::class, isNullable = true),
                Column(name = "lumo_luokka", kClass = String::class, sqlType = "lumo_luokka"),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    NORO_VIIVAT(
        layerName = "noro_viivat",
        sqlInsertStatement = SQL_INSERT_NORO_VIIVAT,
        columns =
            listOf(
                Column(name = "geom", kClass = LineString::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    LUONTOTYYPIT_ALUEET(
        layerName = "luontotyypit_alueet",
        sqlInsertStatement = SQL_INSERT_LUONTOTYYPIT_ALUEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "vuosi", kClass = Int::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "nimi", kClass = String::class, isNullable = true),
                Column(
                    name = "luontotyyppi_paaryhma",
                    kClass = String::class,
                    sqlType = "luontotyyppi_paaryhma",
                ),
                Column(name = "luontotyyppi", kClass = String::class),
                Column(
                    name = "uhanalaisuusluokka",
                    kClass = String::class,
                    sqlType = "IUCN_luokka_luontotyypit",
                ),
                Column(name = "edustavuus", kClass = String::class, sqlType = "edustavuus_luokka"),
                Column(name = "kuvaus", kClass = String::class),
                Column(name = "lisatieto", kClass = String::class),
                Column(name = "ominaislajit", kClass = String::class),
                Column(name = "uhanalaiset_lajit", kClass = String::class, isNullable = true),
                Column(name = "lahopuusto", kClass = String::class),
                Column(
                    name = "lumo_luokka",
                    kClass = String::class,
                    sqlType = "luontotyyppi_lumo_luokka",
                ),
                Column(name = "viite", kClass = String::class, isNullable = true),
                Column(name = "natura_luontotyyppi", kClass = String::class, isNullable = true),
                Column(
                    name = "natura_edustavuus",
                    kClass = String::class,
                    isNullable = true,
                    sqlType = "natura_edustavuus_luokka",
                ),
                Column(
                    name = "lakityyppi",
                    kClass = String::class,
                    isNullable = true,
                    valueListTable = "valintalista_lakityyppi",
                ),
            ),
    ),
    LUONTOTYYPIT_EKOLOGINEN_TILA(
        layerName = "luontotyypit_ekologinen_tila",
        sqlInsertStatement = SQL_INSERT_LUONTOTYYPIT_EKOLOGINEN_TILA,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "vuosi", kClass = Int::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "nimi", kClass = String::class, isNullable = true),
                Column(
                    name = "paaryhma",
                    kClass = String::class,
                    valueListTable = "valintalista_ekologinen_tila_paaryhma",
                ),
                Column(
                    name = "luontotyyppi",
                    kClass = String::class,
                    valueListTable = "valintalista_ekologinen_tila_luontotyyppi",
                ),
                Column(
                    name = "uhanalaisuusluokka",
                    kClass = String::class,
                    sqlType = "IUCN_luokka_luontotyypit",
                ),
                Column(
                    name = "edustavuus",
                    kClass = String::class,
                    isNullable = true,
                    sqlType = "edustavuus_luokka",
                ),
                Column(
                    name = "lakityyppi",
                    kClass = String::class,
                    isNullable = true,
                    valueListTable = "valintalista_lakityyppi",
                ),
                Column(name = "kuvaus", kClass = String::class),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "ominaislajit", kClass = String::class, isNullable = true),
                Column(name = "uhanalaiset_lajit", kClass = String::class, isNullable = true),
                Column(
                    name = "lumo_luokka",
                    kClass = String::class,
                    sqlType = "luontotyyppi_lumo_luokka",
                ),
                // Do not write pinta_ala to DB. Keep it only in the template.
                Column(name = "pinta_ala", kClass = Double::class, isNullable = true),
                Column(name = "ekol_tila", kClass = Double::class),
                Column(name = "ekol_tila_kuvaus", kClass = String::class, isNullable = true),
                Column(name = "ekol_tila_suositukset", kClass = String::class, isNullable = true),
            ) +
                ECOLOGICAL_STATE_INDICATORS.map { indicator ->
                    Column(name = indicator, kClass = Double::class, isNullable = true)
                } +
                Column(name = "viite", kClass = String::class, isNullable = true),
        overlappingGeometriesAllowed = false,
        getFeatureRules = Handle::getEcologicalStateRules,
    ),
    EKOYHTEYDET_ALUEET(
        layerName = "ekoyhteydet_alueet",
        sqlInsertStatement = SQL_INSERT_EKOYHTEYDET_ALUEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "laatu", kClass = String::class, sqlType = "yhteyden_laatu"),
                Column(name = "lisatieto", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    EKOYHTEYDET_VIIVAT(
        layerName = "ekoyhteydet_viivat",
        sqlInsertStatement = SQL_INSERT_EKOYHTEYDET_VIIVAT,
        columns =
            listOf(
                Column(name = "geom", kClass = LineString::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "laatu", kClass = String::class, sqlType = "yhteyden_laatu"),
                Column(name = "lisatieto", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    LAHTEET_PISTEET(
        layerName = "lahteet_pisteet",
        sqlInsertStatement = SQL_INSERT_LAHTEET_PISTEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Point::class),
                Column(name = "pvm", kClass = Date::class),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "tyyppi", kClass = String::class),
                Column(name = "lisatieto", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    VIERASLAJIT_ALUEET(
        layerName = "vieraslajit_alueet",
        sqlInsertStatement = SQL_INSERT_VIERASLAJIT_ALUEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Polygon::class),
                Column(name = "pvm", kClass = Date::class),
                Column(
                    name = "elioryhma",
                    kClass = String::class,
                    sqlType = "vieraslajit_elioryhma",
                ),
                Column(name = "tieteellinen_nimi", kClass = String::class),
                Column(name = "suomenkielinen_nimi", kClass = String::class),
                Column(name = "yksilo_maara", kClass = Int::class, isNullable = true),
                Column(name = "yksikko", kClass = String::class, isNullable = true),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                // Do not write pinta_ala to DB. Keep it only in the template.
                Column(name = "pinta_ala", kClass = Double::class, isNullable = true),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    ),
    VIERASLAJIT_PISTEET(
        layerName = "vieraslajit_pisteet",
        sqlInsertStatement = SQL_INSERT_VIERASLAJIT_PISTEET,
        columns =
            listOf(
                Column(name = "geom", kClass = Point::class),
                Column(name = "pvm", kClass = Date::class),
                Column(
                    name = "elioryhma",
                    kClass = String::class,
                    sqlType = "vieraslajit_elioryhma",
                ),
                Column(name = "tieteellinen_nimi", kClass = String::class),
                Column(name = "suomenkielinen_nimi", kClass = String::class),
                Column(name = "yksilo_maara", kClass = Int::class, isNullable = true),
                Column(name = "yksikko", kClass = String::class, isNullable = true),
                Column(name = "lisatieto", kClass = String::class, isNullable = true),
                Column(name = "koordinaatti_tarkkuus", kClass = Double::class, isNullable = true),
                Column(
                    name = "tarkkuus",
                    kClass = String::class,
                    sqlType = "luontotieto_mittaustyyppi",
                    isNullable = true,
                ),
                Column(name = "havaitsija", kClass = String::class),
                Column(name = "viite", kClass = String::class, isNullable = true),
            ),
    );

    companion object {
        val valueListTables: List<String> by lazy {
            entries.flatMap { it.columns }.mapNotNull { it.valueListTable }.distinct()
        }
    }
}

fun Handle.insertPaikkatieto(
    tableDefinition: TableDefinition,
    report: Report,
    data: Sequence<GpkgFeature>,
    params: Map<String, Any?> = emptyMap(),
    overrideReportName: Boolean = false,
): Array<Int> {
    val batchInsert = prepareBatch(tableDefinition.sqlInsertStatement)
    val featureRules = tableDefinition.getFeatureRules?.invoke(this)
    data.forEach {
        val reportName = if (overrideReportName) it.columns["viite"] ?: report.name else report.name
        batchInsert.add(
            convertColumnsWithGeometry(it.columns)
                .plus(featureRules?.calculateColumns(it.columns) ?: emptyMap())
                .plus("reportId" to report.id)
                .plus("reportName" to reportName)
                .plus(params)
        )
    }
    return batchInsert.execute().toTypedArray()
}

fun Handle.deletePaikkatieto(tableDefinition: TableDefinition, reportId: UUID): Int {
    val deleteQuery = "DELETE FROM ${tableDefinition.layerName} WHERE selvitys_id = :reportId"
    return createUpdate(deleteQuery).bind("reportId", reportId).execute()
}

fun Handle.updateAluerajausLuontoselvitystilaus(reportId: UUID, order: Order): Int =
    createQuery(
            """
        WITH updated AS (
            UPDATE aluerajaus_luontoselvitystilaus
                SET tilauksen_nimi = :name,
                    tilauksen_tekija = :contactPerson,
                    tilausyksikko = :unit,
                    tilaus_vuosi = :year
            WHERE selvitys_id = :reportId
            RETURNING *
        )
        SELECT COUNT(*) FROM updated;
            """
        )
        .bind("reportId", reportId)
        .bind("name", order.name)
        .bind("contactPerson", order.contactPerson)
        .bind("unit", order.orderingUnit?.joinToString(","))
        .bind("year", order.year)
        .mapTo<Int>()
        .one()

fun Handle.updateAluerajausLuontoselvitystilausSelvitysTila(
    reportId: UUID,
    reportApproved: Boolean,
): Int =
    createQuery(
            """
        WITH updated AS (
            UPDATE aluerajaus_luontoselvitystilaus
                SET selvitys_tila = :selvitys_tila
            WHERE selvitys_id = :reportId
            RETURNING *
        )
        SELECT COUNT(*) FROM updated;
            """
        )
        .bind("reportId", reportId)
        .bind("selvitys_tila", if (reportApproved) "Hyväksytty" else "Lähetetty")
        .mapTo<Int>()
        .one()

fun Handle.deleteAluerajausLuontoselvitystilaus(reportId: UUID): Int =
    createUpdate("DELETE FROM aluerajaus_luontoselvitystilaus WHERE selvitys_id = :reportId")
        .bind("reportId", reportId)
        .execute()

private const val SQL_INSERT_ALUERAJAUS_LUONTOSELVITYSTILAUS =
    """
        INSERT INTO aluerajaus_luontoselvitystilaus (
            tilauksen_nimi,
            tilauksen_tekija,
            tilausyksikko,
            selvitys_id,
            selvitys_linkki,
            selvitys_tila,
            geom,
            tilaus_vuosi
        ) VALUES (
            :name,
            :contactPerson,
            :unit,
            :reportId,
            :reportLink,
            :reportStatus,
            ST_GeomFromWKB(:geom, 3879),
            :year
        )
        RETURNING id
    """

private const val SQL_INSERT_ALUERAJAUS_LUONTOSELVITYS =
    """
        INSERT INTO aluerajaus_luontoselvitys (
            selvitys_nimi,
            selvitys_vuosi,
            selvitys_tekija,
            tilausyksikko,
            selvitys_id,
            selvitys_linkki,
            selvitys_raportti_linkki,
            lisatieto,
            selvitetyt_tiedot,
            geom
        ) VALUES (
            :name,
            :year,
            :contactPerson,
            :unit,
            :reportId,
            :reportLink,
            :reportDocumentLink,
            :additionalInformation,
            :surveyedData,
            ST_GeomFromWKB(:geom, 3879)
        )
        RETURNING id
    """

private const val SQL_INSERT_LIITO_ORAVA_PISTEET =
    """
    INSERT INTO liito_orava_pisteet (
        pvm,
        havaitsija,
        puulaji,
        halkaisija,
        papanamaara,
        pesa,
        pesatyyppi,
        pesankorkeus,
        lisatieto,
        viite,
        kunta,
        tarkkuus,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :puulaji,
        :halkaisija,
        :papanamaara,
        :pesa,
        :pesatyyppi::liito_orava_pesatyyppi,
        :pesankorkeus,
        :lisatieto,
        :reportName,
        :kunta,
        :tarkkuus::luontotieto_mittaustyyppi,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_LIITO_ORAVA_ALUEET =
    """
    INSERT INTO liito_orava_alueet (
        pvm,
        havaitsija,
        aluetyyppi,
        aluekuvaus,
        lisatieto,
        viite,
        kunta,
        tarkkuus,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :aluetyyppi::liito_orava_aluetyyppi,
        :aluekuvaus,
        :lisatieto,
        :reportName,
        :kunta,
        :tarkkuus::luontotieto_mittaustyyppi,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_LIITO_ORAVA_YHTEYSVIIVAT =
    """
    INSERT INTO liito_orava_yhteysviivat (
        pvm,
        havaitsija,
        laatu,
        luokka,
        lisatieto,
        viite,
        kunta,
        tarkkuus,
        geom,
        selvitys_id
    )
    VALUES (
        :pvm,
        :havaitsija,
        :laatu::liito_orava_yhteyden_laatu,
        :luokka::liito_orava_yhteyden_luokka,
        :lisatieto,
        :reportName,
        :kunta,
        :tarkkuus::luontotieto_mittaustyyppi,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_MUUT_HUOMIOITAVAT_LAJIT_PISTEET =
    """
    INSERT INTO muut_huomioitavat_lajit_pisteet (
        pvm,
        elioryhma,
        tieteellinen_nimi,
        suomenkielinen_nimi,
        "IUCN_luokka",
        direktiivi,
        paikan_nimi,
        havaintopaikan_kuvaus,
        koordinaatti_tarkkuus,
        tarkkuus,
        yksilo_maara,
        yksikko,
        lisatieto,
        viite,
        havaitsija,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :elioryhma::muut_huomioitavat_lajit_elioryhma,
        :tieteellinen_nimi,
        :suomenkielinen_nimi,
        :IUCN_luokka::"IUCN_luokka_lajit",
        :direktiivi,
        :paikan_nimi,
        :havaintopaikan_kuvaus,
        :koordinaatti_tarkkuus,
        :tarkkuus::luontotieto_mittaustyyppi,
        :yksilo_maara,
        :yksikko,
        :lisatieto,
        :reportName,
        :havaitsija,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_MUUT_HUOMIOITAVAT_LAJIT_VIIVAT =
    """
    INSERT INTO muut_huomioitavat_lajit_viivat (
        pvm,
        elioryhma,
        tieteellinen_nimi,
        suomenkielinen_nimi,
        "IUCN_luokka",
        direktiivi,
        havaintopaikan_kuvaus,
        laji_luokitus,
        lisatieto,
        viite,
        havaitsija,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :elioryhma::muut_huomioitavat_lajit_elioryhma,
        :tieteellinen_nimi,
        :suomenkielinen_nimi,
        :IUCN_luokka::"IUCN_luokka_lajit",
        :direktiivi,
        :havaintopaikan_kuvaus,
        :laji_luokitus,
        :lisatieto,
        :reportName,
        :havaitsija,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_MUUT_HUOMIOITAVAT_LAJIT_ALUEET =
    """
    INSERT INTO muut_huomioitavat_lajit_alueet (
        pvm,
        elioryhma,
        tieteellinen_nimi,
        suomenkielinen_nimi,
        "IUCN_luokka",
        direktiivi,
        havaintopaikan_kuvaus,
        laji_luokitus,
        yksilo_maara,
        yksikko,
        lisatieto,
        viite,
        havaitsija,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :elioryhma::muut_huomioitavat_lajit_elioryhma,
        :tieteellinen_nimi,
        :suomenkielinen_nimi,
        :IUCN_luokka::"IUCN_luokka_lajit",
        :direktiivi,
        :havaintopaikan_kuvaus,
        :laji_luokitus,
        :yksilo_maara,
        :yksikko,
        :lisatieto,
        :reportName,
        :havaitsija,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_LEPAKKO_VIIVAT =
    """
    INSERT INTO lepakko_viivat (
        pvm,
        havaitsija,
        kuvaus,
        lisatieto,
        viite,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :kuvaus,
        :lisatieto,
        :reportName,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_LEPAKKO_ALUEET =
    """
    INSERT INTO lepakko_alueet (
        pvm,
        havaitsija,
        luokka,
        lisatieto,
        viite,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :luokka::lepakko_luokka,
        :lisatieto,
        :reportName,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_LUMO_ALUEET =
    """
    INSERT INTO lumo_alueet (
        pvm,
        havaitsija,
        nimi,
        lumo_luokka,
        lisatieto,
        viite,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :nimi,
        :lumo_luokka::lumo_luokka,
        :lisatieto,
        :reportName,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_NORO_VIIVAT =
    """
    INSERT INTO noro_viivat (
        pvm,
        havaitsija,
        lisatieto,
        viite,
        geom,
        selvitys_id
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :lisatieto,
        :reportName,
        ST_GeomFromWKB(:geom, 3879),
        :reportId
    )
    RETURNING id
    """

private const val SQL_INSERT_LUONTOTYYPIT_ALUEET =
    """
    INSERT INTO luontotyypit_alueet (
        vuosi,
        havaitsija,
        nimi,
        luontotyyppi_paaryhma,
        luontotyyppi,
        uhanalaisuusluokka,
        edustavuus,
        kuvaus,
        lisatieto,
        ominaislajit,
        uhanalaiset_lajit,
        lahopuusto,
        lumo_luokka,
        viite,
        selvitys_id,
        geom,
        natura_luontotyyppi,
        natura_edustavuus,
        lakityyppi
    )
    VALUES (
        :vuosi,
        :havaitsija,
        :nimi,
        :luontotyyppi_paaryhma::luontotyyppi_paaryhma,
        :luontotyyppi,
        :uhanalaisuusluokka::"IUCN_luokka_luontotyypit",
        :edustavuus::edustavuus_luokka,
        :kuvaus,
        :lisatieto,
        :ominaislajit,
        :uhanalaiset_lajit,
        :lahopuusto,
        :lumo_luokka::luontotyyppi_lumo_luokka,
        :reportName,
        :reportId,
        ST_GeomFromWKB(:geom, 3879),
        :natura_luontotyyppi,
        :natura_edustavuus::natura_edustavuus_luokka,
        :lakityyppi
    )
    RETURNING id
    """

private val SQL_INSERT_LUONTOTYYPIT_EKOLOGINEN_TILA =
    """
    INSERT INTO luontotyypit_ekologinen_tila (
        vuosi,
        havaitsija,
        nimi,
        paaryhma,
        luontotyyppi,
        uhanalaisuusluokka,
        edustavuus,
        lakityyppi,
        kuvaus,
        lisatieto,
        ominaislajit,
        uhanalaiset_lajit,
        lumo_luokka,
        viite,
        selvitys_id,
        ekol_tila,
        ekol_tila_automaattinen,
        ekol_tila_kuvaus,
        ekol_tila_suositukset,
        ${ECOLOGICAL_STATE_INDICATORS.joinToString(", ")},
        geom
    )
    VALUES (
        :vuosi,
        :havaitsija,
        :nimi,
        :paaryhma,
        :luontotyyppi,
        :uhanalaisuusluokka::"IUCN_luokka_luontotyypit",
        :edustavuus::edustavuus_luokka,
        :lakityyppi,
        :kuvaus,
        :lisatieto,
        :ominaislajit,
        :uhanalaiset_lajit,
        :lumo_luokka::luontotyyppi_lumo_luokka,
        :reportName,
        :reportId,
        :ekol_tila,
        :ekol_tila_automaattinen,
        :ekol_tila_kuvaus,
        :ekol_tila_suositukset,
        ${ECOLOGICAL_STATE_INDICATORS.joinToString(", ") { ":$it" }},
        ST_GeomFromWKB(:geom, 3879)
    )
    RETURNING id
    """

private const val SQL_INSERT_EKOYHTEYDET_ALUEET =
    """
    INSERT INTO ekoyhteydet_alueet (
        pvm,
        havaitsija,
        laatu,
        lisatieto,
        viite,
        selvitys_id,
        geom
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :laatu::yhteyden_laatu,
        :lisatieto,
        :reportName,
        :reportId,
        ST_GeomFromWKB(:geom, 3879)
    )
    RETURNING id
    """

private const val SQL_INSERT_EKOYHTEYDET_VIIVAT =
    """
    INSERT INTO ekoyhteydet_viivat (
        pvm,
        havaitsija,
        laatu,
        lisatieto,
        viite,
        selvitys_id,
        geom
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :laatu::yhteyden_laatu,
        :lisatieto,
        :reportName,
        :reportId,
        ST_GeomFromWKB(:geom, 3879)
    )
    RETURNING id
    """

private const val SQL_INSERT_LAHTEET_PISTEET =
    """
    INSERT INTO lahteet_pisteet (
        pvm,
        havaitsija,
        tyyppi,
        lisatieto,
        viite,
        selvitys_id,
        geom
    ) 
    VALUES (
        :pvm,
        :havaitsija,
        :tyyppi,
        :lisatieto,
        :reportName,
        :reportId,
        ST_GeomFromWKB(:geom, 3879)
    )
    RETURNING id
    """

private const val SQL_INSERT_VIERASLAJIT_ALUEET =
    """
    INSERT INTO vieraslajit_alueet (
        pvm,
        elioryhma,
        tieteellinen_nimi,
        suomenkielinen_nimi,
        yksilo_maara,
        yksikko,
        lisatieto,
        havaitsija,
        viite,
        selvitys_id,
        geom
    ) 
    VALUES (
        :pvm,
        :elioryhma::vieraslajit_elioryhma,
        :tieteellinen_nimi,
        :suomenkielinen_nimi,
        :yksilo_maara,
        :yksikko,
        :lisatieto,
        :havaitsija,
        :reportName,
        :reportId,
        ST_GeomFromWKB(:geom, 3879)
    )
    RETURNING id
    """

private const val SQL_INSERT_VIERASLAJIT_PISTEET =
    """
    INSERT INTO vieraslajit_pisteet (
        pvm,
        elioryhma,
        tieteellinen_nimi,
        suomenkielinen_nimi,
        yksilo_maara,
        yksikko,
        koordinaatti_tarkkuus,
        tarkkuus,
        lisatieto,
        havaitsija,
        viite,
        selvitys_id,
        geom
    ) 
    VALUES (
        :pvm,
        :elioryhma::vieraslajit_elioryhma,
        :tieteellinen_nimi,
        :suomenkielinen_nimi,
        :yksilo_maara,
        :yksikko,
        :koordinaatti_tarkkuus,
        :tarkkuus::luontotieto_mittaustyyppi,
        :lisatieto,
        :havaitsija,
        :reportName,
        :reportId,
        ST_GeomFromWKB(:geom, 3879)
    )
    RETURNING id
    """

data class CodedValue(val code: Int, val label: String)

fun Handle.getCodedValues(column: Column): List<CodedValue>? {
    val codedValuesQuery =
        when {
            column.sqlType != null ->
                """
                SELECT (ordinal - 1)::int AS code, label::text AS label
                FROM unnest(enum_range(NULL::"${column.sqlType}")) WITH ORDINALITY AS enum_value(label, ordinal)
                ORDER BY ordinal
                """

            column.valueListTable != null ->
                """
                SELECT kokonaislukuarvo AS code, nimi AS label
                FROM ${column.valueListTable}
                ORDER BY kokonaislukuarvo
                """

            else -> return null
        }
    return createQuery(codedValuesQuery).mapTo<CodedValue>().list()
}

private fun convertColumnsWithGeometry(map: Map<String, Any?>): Map<String, Any?> =
    map.mapValues { (_, value) ->
        when (value) {
            is Geometry -> WKBWriter().write(value)
            else -> value
        }
    }
