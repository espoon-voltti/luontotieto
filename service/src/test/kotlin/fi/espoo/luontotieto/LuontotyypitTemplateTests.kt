// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.luontotieto

import fi.espoo.luontotieto.domain.DocumentType
import fi.espoo.luontotieto.domain.OrderController
import fi.espoo.luontotieto.domain.OrderDocumentType
import fi.espoo.luontotieto.domain.OrderReportDocument
import fi.espoo.luontotieto.domain.Report
import fi.espoo.luontotieto.domain.ReportController
import fi.espoo.paikkatieto.reader.GpkgValidationError
import fi.espoo.paikkatieto.reader.GpkgValidationErrorReason
import java.io.File
import java.sql.DriverManager
import java.util.UUID
import kotlin.io.path.createTempFile
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.geotools.api.data.DataStoreFinder
import org.geotools.api.data.Transaction
import org.geotools.geopkg.GeoPkgDataStoreFactory
import org.jdbi.v3.core.kotlin.inTransactionUnchecked
import org.jdbi.v3.core.kotlin.mapTo
import org.locationtech.jts.io.WKTReader
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.mock.web.MockMultipartFile

class LuontotyypitTemplateTests : FullApplicationTest() {
    @Autowired lateinit var reportController: ReportController

    @Autowired lateinit var orderController: OrderController

    private val hectareSquare =
        "POLYGON((25490000 6670000, 25490100 6670000, 25490100 6670100, 25490000 6670100, 25490000 6670000))"
    private val neighbouringTwoHectares =
        "POLYGON((25490100 6670000, 25490300 6670000, 25490300 6670100, 25490100 6670100, 25490100 6670000))"
    private val selfIntersectingPolygon =
        "POLYGON((25490400 6670000, 25490500 6670100, 25490500 6670000, 25490400 6670100, 25490400 6670000))"
    private val squareOverlappingHectareSquare =
        "POLYGON((25490050 6670050, 25490150 6670050, 25490150 6670150, 25490050 6670150, 25490050 6670050))"

    private val moreenikivikko =
        mapOf(
            "paaryhma" to "Kalliot ja kivikot",
            "luontotyyppi" to "Moreenikivikot",
            "koko_ja_vaihtelevuus" to 0.75,
        )

    private fun ecologicalStateFeature(
        polygon: String,
        overrides: Map<String, Any?> = emptyMap(),
    ): Map<String, Any?> =
        mapOf(
            "geom" to WKTReader().read(polygon),
            "vuosi" to 2026,
            "havaitsija" to "Luontoselvitys Oy",
            "paaryhma" to "Itämeri",
            "luontotyyppi" to "Haurupohjat",
            "uhanalaisuusluokka" to "Ei arvioitu",
            "lakityyppi" to "LsL",
            "kuvaus" to "Haurupohja",
            "lumo_luokka" to "1",
            "ekol_tila" to 0.5,
            // The template has pinta_ala, but the area is always calculated from the geometry
            "pinta_ala" to 1234.5,
        ) + overrides

    @Test
    fun `ecological state template has the fields the surveyor fills and the specified codes`() {
        val template = downloadTemplate(DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA)

        DriverManager.getConnection("jdbc:sqlite:$template").use { connection ->
            fun queryStrings(sql: String): List<String> =
                connection.createStatement().use { statement ->
                    statement.executeQuery(sql).use { rows ->
                        generateSequence { if (rows.next()) rows.getString(1) else null }.toList()
                    }
                }

            fun codes(column: String): List<String> =
                queryStrings(
                    """
                    SELECT value || '=' || description
                    FROM gpkg_data_column_constraints
                    WHERE constraint_name = 'luontotyypit_ekologinen_tila_${column}_enum'
                    ORDER BY CAST(value AS INTEGER)
                    """
                )

            val templateColumns =
                queryStrings("SELECT name FROM pragma_table_info('luontotyypit_ekologinen_tila')")
            assertEquals(
                listOf("fid", "geom", "vuosi", "havaitsija", "nimi", "paaryhma", "luontotyyppi"),
                templateColumns.take(7),
            )
            assertEquals(true, templateColumns.contains("pinta_ala"))
            assertEquals(
                emptyList(),
                templateColumns.filter {
                    it in
                        listOf(
                            "id",
                            "viite",
                            "selvitys_id",
                            "luonnonarvo_ha",
                            "ekol_tila_automaattinen",
                        )
                },
            )

            assertEquals(
                listOf(
                    "1=LsL",
                    "2=VL",
                    "3=ML",
                    "4=VL ja ML",
                    "5=VL ja LsL",
                    "6=LsL ja ML",
                    "7=LsL, VL ja ML",
                ),
                codes("lakityyppi"),
            )
            assertEquals(
                listOf(
                    "0=Lehdot",
                    "1=Kangasmetsät",
                    "2=Metsien erikoistyypit",
                    "3=Suot",
                    "4=Kalliot ja kivikot",
                    "5=Itämeri",
                    "6=Rannikko",
                    "7=Sisävedet ja rannat",
                    "8=Perinnebiotoopit",
                    "10=Muu",
                    "11=Rakennettu ympäristö",
                ),
                codes("paaryhma"),
            )
            val luontotyypit = codes("luontotyyppi")
            assertEquals(407, luontotyypit.size)
            assertEquals("0=Haurupohjat", luontotyypit.first())
            assertEquals("406=Turvekankaat", luontotyypit.last())
        }
    }

    @Test
    fun `approving an ecological state file calculates the ecological state and the area`() {
        val reportId = createReport(DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA)
        val file =
            templateWithFeatures(
                DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA,
                listOf(
                    ecologicalStateFeature(hectareSquare, overrides = moreenikivikko),
                    ecologicalStateFeature(neighbouringTwoHectares),
                ),
            )

        val uploadResponse =
            uploadReportFile(reportId, DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA, file)
        assertEquals(HttpStatus.CREATED, uploadResponse.statusCode)

        approve(reportId)

        data class SavedFeature(
            val paaryhma: String,
            val luontotyyppi: String,
            val lakityyppi: String?,
            val viite: String,
            val pintaAla: Double,
            val ekolTila: Double,
            val ekolTilaAutomaattinen: Double?,
            val luonnonarvoHa: Double?,
        )

        val savedFeatures =
            reportController.paikkatietoJdbi.inTransactionUnchecked { tx ->
                tx.createQuery(
                        """
                    SELECT paaryhma, luontotyyppi, lakityyppi, viite, pinta_ala AS "pintaAla", ekol_tila AS "ekolTila",
                        ekol_tila_automaattinen AS "ekolTilaAutomaattinen", luonnonarvo_ha AS "luonnonarvoHa"
                    FROM luontotyypit_ekologinen_tila
                    WHERE selvitys_id = :reportId
                    ORDER BY pinta_ala
                    """
                    )
                    .bind("reportId", reportId)
                    .mapTo<SavedFeature>()
                    .list()
            }

        assertEquals(
            listOf(
                SavedFeature(
                    paaryhma = "Kalliot ja kivikot",
                    luontotyyppi = "Moreenikivikot",
                    lakityyppi = "LsL",
                    viite = "Ekologisen tilan selvitys",
                    pintaAla = 1.0,
                    ekolTila = 0.5,
                    ekolTilaAutomaattinen = 0.8,
                    luonnonarvoHa = 0.8,
                ),
                SavedFeature(
                    paaryhma = "Itämeri",
                    luontotyyppi = "Haurupohjat",
                    lakityyppi = "LsL",
                    viite = "Ekologisen tilan selvitys",
                    pintaAla = 2.0,
                    ekolTila = 0.5,
                    ekolTilaAutomaattinen = null,
                    luonnonarvoHa = null,
                ),
            ),
            savedFeatures,
        )
    }

    @Test
    fun `ecological state file with a missing indicator is rejected`() {
        val reportId = createReport(DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA)
        val file =
            templateWithFeatures(
                DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA,
                listOf(
                    ecologicalStateFeature(
                        hectareSquare,
                        overrides = moreenikivikko - "koko_ja_vaihtelevuus",
                    )
                ),
            )

        val uploadResponse =
            uploadReportFile(reportId, DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA, file)

        assertEquals(HttpStatus.BAD_REQUEST, uploadResponse.statusCode)
        assertEquals(
            listOf(
                GpkgValidationError(
                    id = "luontotyypit_ekologinen_tila.1",
                    column = "koko_ja_vaihtelevuus",
                    value = "9.3.3",
                    reason = GpkgValidationErrorReason.MISSING_INDICATOR,
                )
            ),
            uploadResponse.body,
        )
    }

    @Test
    fun `ecological state file with overlapping polygons is rejected`() {
        val reportId = createReport(DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA)
        val file =
            templateWithFeatures(
                DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA,
                listOf(
                    ecologicalStateFeature(hectareSquare),
                    ecologicalStateFeature(neighbouringTwoHectares),
                    ecologicalStateFeature(squareOverlappingHectareSquare),
                ),
            )

        val uploadResponse =
            uploadReportFile(reportId, DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA, file)

        assertEquals(HttpStatus.BAD_REQUEST, uploadResponse.statusCode)
        assertEquals(
            listOf(
                GpkgValidationError(
                    id = "luontotyypit_ekologinen_tila.1",
                    column = "geom",
                    value = "luontotyypit_ekologinen_tila.3",
                    reason = GpkgValidationErrorReason.OVERLAPPING_GEOMETRY,
                ),
                GpkgValidationError(
                    id = "luontotyypit_ekologinen_tila.2",
                    column = "geom",
                    value = "luontotyypit_ekologinen_tila.3",
                    reason = GpkgValidationErrorReason.OVERLAPPING_GEOMETRY,
                ),
            ),
            uploadResponse.body,
        )
    }

    @Test
    fun `ecological state file with a self-intersecting polygon is rejected`() {
        val reportId = createReport(DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA)
        val file =
            templateWithFeatures(
                DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA,
                listOf(
                    ecologicalStateFeature(hectareSquare),
                    ecologicalStateFeature(selfIntersectingPolygon),
                ),
            )

        val uploadResponse =
            uploadReportFile(reportId, DocumentType.LUONTOTYYPIT_EKOLOGINEN_TILA, file)

        assertEquals(HttpStatus.BAD_REQUEST, uploadResponse.statusCode)
        assertEquals(
            listOf(
                GpkgValidationError(
                    id = "luontotyypit_ekologinen_tila.2",
                    column = "geom",
                    value = null,
                    reason = GpkgValidationErrorReason.INVALID_GEOMETRY,
                )
            ),
            uploadResponse.body,
        )
    }

    @Test
    fun `luontotyypit_alueet accepts overlapping polygons and saves lakityyppi`() {
        val reportId = createReport(DocumentType.LUONTOTYYPIT_ALUEET)
        val luontotyyppiAlue =
            mapOf(
                "vuosi" to 2026,
                "havaitsija" to "Luontoselvitys Oy",
                "luontotyyppi_paaryhma" to "Lehdot",
                "luontotyyppi" to "Tuore keskiravinteinen lehto",
                "uhanalaisuusluokka" to "Ei arvioitu",
                "edustavuus" to "Hyvä (2)",
                "kuvaus" to "Lehto",
                "lisatieto" to "-",
                "ominaislajit" to "-",
                "lahopuusto" to "-",
                "lumo_luokka" to "1",
            )
        val file =
            templateWithFeatures(
                DocumentType.LUONTOTYYPIT_ALUEET,
                listOf(
                    luontotyyppiAlue +
                        mapOf(
                            "geom" to WKTReader().read(hectareSquare),
                            "lakityyppi" to "VL ja ML",
                        ),
                    luontotyyppiAlue +
                        mapOf("geom" to WKTReader().read(squareOverlappingHectareSquare)),
                ),
            )

        val uploadResponse = uploadReportFile(reportId, DocumentType.LUONTOTYYPIT_ALUEET, file)
        assertEquals(HttpStatus.CREATED, uploadResponse.statusCode)

        approve(reportId)

        val savedLakityypit =
            reportController.paikkatietoJdbi.inTransactionUnchecked { tx ->
                tx.createQuery(
                        "SELECT lakityyppi FROM luontotyypit_alueet WHERE selvitys_id = :reportId ORDER BY id"
                    )
                    .bind("reportId", reportId)
                    .mapTo(String::class.java)
                    .list()
            }
        assertEquals("VL ja ML", savedLakityypit.first())
        assertNull(savedLakityypit.last())
    }

    private fun createReport(documentType: DocumentType): UUID {
        val createOrderResponse =
            createOrderAndReport(
                controller = orderController,
                reportDocuments = listOf(OrderReportDocument("Luontotyypit", documentType)),
            )
        reportController.updateReport(
            adminUser,
            createOrderResponse.reportId,
            Report.Companion.ReportInput(
                name = "Ekologisen tilan selvitys",
                isPublic = false,
                noObservations = emptyList(),
            ),
        )
        File("src/test/resources/test-data/aluerajaus_luontoselvitys.gpkg").inputStream().use {
            orderController.uploadOrderFile(
                user = adminUser,
                orderId = createOrderResponse.orderId,
                file =
                    MockMultipartFile(
                        "aluerajaus_luontoselvitys_tilaus.gpkg",
                        "aluerajaus_luontoselvitys_tilaus.gpkg",
                        "application/geopackage+sqlite3",
                        it,
                    ),
                description = "Alustava aluerajaus tilaukselle.",
                documentType = OrderDocumentType.ORDER_AREA,
                id = UUID.randomUUID().toString(),
            )
        }
        return createOrderResponse.reportId
    }

    private fun approve(reportId: UUID) {
        uploadReportFile(
            reportId,
            DocumentType.ALUERAJAUS_LUONTOSELVITYS,
            File("src/test/resources/test-data/aluerajaus_luontoselvitys.gpkg").readBytes(),
        )
        reportController.approveReport(adminUser, reportId, false, null)
    }

    private fun uploadReportFile(
        reportId: UUID,
        documentType: DocumentType,
        file: ByteArray,
    ): ResponseEntity<List<GpkgValidationError>> {
        val fileName = "${documentType.tableDefinition?.layerName}.gpkg"
        return reportController.uploadReportFile(
            user = adminUser,
            reportId = reportId,
            file = MockMultipartFile(fileName, fileName, "application/geopackage+sqlite3", file),
            description = null,
            documentType = documentType,
            id = UUID.randomUUID().toString(),
        )
    }

    private fun downloadTemplate(documentType: DocumentType) =
        createTempFile("template-", ".gpkg").also { template ->
            template.writeBytes(
                reportController.getGpkgTemplate(documentType).body!!.contentAsByteArray
            )
        }

    private fun templateWithFeatures(
        documentType: DocumentType,
        features: List<Map<String, Any?>>,
    ): ByteArray {
        val template = downloadTemplate(documentType)
        val dataStore =
            DataStoreFinder.getDataStore(
                mapOf(
                    GeoPkgDataStoreFactory.DBTYPE.key to GeoPkgDataStoreFactory.DBTYPE.sample,
                    GeoPkgDataStoreFactory.DATABASE.key to template.toString(),
                )
            )
        try {
            dataStore
                .getFeatureWriterAppend(
                    documentType.tableDefinition!!.layerName,
                    Transaction.AUTO_COMMIT,
                )
                .use { writer ->
                    features.forEach { attributes ->
                        val feature = writer.next()
                        attributes.forEach { (name, value) -> feature.setAttribute(name, value) }
                        writer.write()
                    }
                }
        } finally {
            dataStore.dispose()
        }
        return template.readBytes()
    }
}
