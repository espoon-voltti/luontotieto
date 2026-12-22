// SPDX-FileCopyrightText: 2023-2024 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto

import fi.espoo.luontotieto.domain.PaikkaTietoEnum
import fi.espoo.paikkatieto.domain.TableDefinition
import fi.espoo.paikkatieto.reader.GpkgFeature
import fi.espoo.paikkatieto.reader.GpkgReader
import fi.espoo.paikkatieto.reader.GpkgValidationError
import fi.espoo.paikkatieto.reader.GpkgValidationErrorReason
import java.io.File
import java.io.IOException
import java.sql.Date
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import org.locationtech.jts.io.WKTReader

class GpkgReaderTest {
    @Test
    fun `reads liito_orava_pisteet GeoPackage file`() {
        val file = File("src/test/resources/test-data/liito_orava_pisteet.gpkg")
        val point1 =
            WKTReader().read("POINT(25478090.217030223 6679589.505727745)").also { it.srid = 3879 }
        val point2 =
            WKTReader().read("POINT(25477822.196581766 6679874.633864404)").also { it.srid = 3879 }

        val expected =
            listOf(
                GpkgFeature(
                    id = "liito_orava_pisteet.1",
                    columns =
                        mapOf<String, Any?>(
                            "geom" to point1,
                            "pvm" to Date.valueOf("2024-03-17"),
                            "havaitsija" to "Hannu Havaitsija",
                            "puulaji" to "Koivu",
                            "halkaisija" to 60,
                            "papanamaara" to 1,
                            "pesa" to false,
                            "pesatyyppi" to "Pönttö",
                            "pesankorkeus" to 2,
                            "lisatieto" to null,
                            "kunta" to 79,
                            "tarkkuus" to "GPS",
                            "viite" to "11",
                        ),
                    errors = emptyList(),
                ),
                GpkgFeature(
                    id = "liito_orava_pisteet.2",
                    columns =
                        mapOf<String, Any?>(
                            "geom" to point2,
                            "pvm" to Date.valueOf("2024-03-10"),
                            "havaitsija" to "Hannu Havaitsija",
                            "puulaji" to "Mänty",
                            "halkaisija" to 34,
                            "papanamaara" to 1,
                            "pesa" to true,
                            "pesatyyppi" to "Kolo",
                            "pesankorkeus" to 11,
                            "lisatieto" to null,
                            "kunta" to 79,
                            "tarkkuus" to "Muu",
                            "viite" to "Espoo",
                        ),
                    errors = emptyList(),
                ),
            )
        GpkgReader(file, TableDefinition.LIITO_ORAVA_PISTEET, emptyList()).use { reader ->
            val actual = reader.asSequence().toList()
            assertEquals(expected, actual)
        }
    }

    @Test
    fun `reads liito_orava_alueet GeoPackage file`() {
        val file = File("src/test/resources/test-data/liito_orava_alueet.gpkg")
        val polygon =
            WKTReader()
                .read(
                    """
                    POLYGON ((25477807.241104946 6679802.40297119, 25477911.620408114 6679758.50094668, 25477810.37696384 6679735.205994899, 25477810.37696384 6679735.205994899, 25477807.241104946 6679802.40297119))"
                    """
                        .trimIndent()
                )
                .also { it.srid = 3879 }

        val expected: List<GpkgFeature> =
            listOf(
                GpkgFeature(
                    id = "liito_orava_alueet.1",
                    columns =
                        mapOf<String, Any?>(
                            "geom" to polygon,
                            "pvm" to Date.valueOf("2024-04-20"),
                            "havaitsija" to "Harri Havaitsija",
                            "aluetyyppi" to "Elinalue",
                            "aluekuvaus" to "Alue oravalle",
                            "lisatieto" to null,
                            "kunta" to 79,
                            "tarkkuus" to "Muu",
                            "viite" to "Espoo 4/2024",
                        ),
                    errors = emptyList(),
                )
            )
        GpkgReader(file, TableDefinition.LIITO_ORAVA_ALUEET, emptyList()).use { reader ->
            val actual = reader.asSequence().toList()
            assertEquals(expected, actual)
        }
    }

    @Test
    fun `reads liito_orava_alueet GeoPackage file with errors`() {
        val file = File("src/test/resources/test-data/liito_orava_alueet_broken.gpkg")
        val polygon =
            WKTReader()
                .read(
                    """
                    POLYGON ((25477807.241104946 6679802.40297119, 25477911.620408114 6679758.50094668, 25477810.37696384 6679735.205994899, 25477810.37696384 6679735.205994899, 25477807.241104946 6679802.40297119))"
                    """
                        .trimIndent()
                )
                .also { it.srid = 3879 }

        val expected: List<GpkgFeature> =
            listOf(
                GpkgFeature(
                    id = "liito_orava_alueet.1",
                    columns =
                        mapOf<String, Any?>(
                            "geom" to polygon,
                            "pvm" to Date.valueOf("2024-04-20"),
                            "havaitsija" to "Harri Havaitsija",
                            "aluetyyppi" to "Elinalue",
                            "aluekuvaus" to "Alue oravalle",
                            "lisatieto" to null,
                            "kunta" to "79",
                            "tarkkuus" to null,
                            "viite" to "Espoo 4/2024",
                        ),
                    errors =
                        listOf(
                            GpkgValidationError(
                                id = "liito_orava_alueet.1",
                                column = "aluetyyppi",
                                value = "Elinalue",
                                reason = GpkgValidationErrorReason.INVALID_VALUE,
                            ),
                            GpkgValidationError(
                                id = "liito_orava_alueet.1",
                                column = "kunta",
                                value = "79",
                                reason = GpkgValidationErrorReason.WRONG_TYPE,
                            ),
                            GpkgValidationError(
                                id = "liito_orava_alueet.1",
                                column = "tarkkuus",
                                value = null,
                                reason = GpkgValidationErrorReason.IS_NULL,
                            ),
                        ),
                )
            )
        GpkgReader(
                file,
                TableDefinition.LIITO_ORAVA_ALUEET,
                listOf(PaikkaTietoEnum("liito_orava_aluetyyppi", "Ydinalue", 0)),
            )
            .use { reader ->
                val actual = reader.asSequence().toList()
                assertEquals(expected, actual)
            }
    }

    @Test
    fun `reads liito_orava_alueet Geopackage file with missing enums`() {
        // File is missing enum definitions, but contains int values that map to enums
        val file = File("src/test/resources/test-data/liito_orava_alueet_no_enums.gpkg")

        val validEnums =
            listOf(
                PaikkaTietoEnum("liito_orava_aluetyyppi", "Ydinalue", 0),
                PaikkaTietoEnum("liito_orava_aluetyyppi", "Elinalue", 1),
                PaikkaTietoEnum("liito_orava_aluetyyppi", "Soveltuva", 2),
                PaikkaTietoEnum("luontotieto_mittaustyyppi", "GPS", 0),
                PaikkaTietoEnum("luontotieto_mittaustyyppi", "Muu", 1),
                PaikkaTietoEnum("luontotieto_mittaustyyppi", "Tarkkuusmitattu", 2),
            )

        GpkgReader(file, TableDefinition.LIITO_ORAVA_ALUEET, validEnums).use { reader ->
            val actual = reader.asSequence().toList()
            assertEquals(1, actual.size)
            val feature = actual[0]

            // Int values mapped to correct enum value by index
            assertEquals("Elinalue", feature.columns["aluetyyppi"])
            assertEquals("GPS", feature.columns["tarkkuus"])

            assertEquals(0, feature.errors.size)
        }
    }

    @Test
    fun `maps int values of a file with missing enums by the codes of the value list`() {
        // The file has aluetyyppi 1 and tarkkuus 0
        val file = File("src/test/resources/test-data/liito_orava_alueet_no_enums.gpkg")

        val validEnums =
            listOf(
                PaikkaTietoEnum("liito_orava_aluetyyppi", "Ydinalue", 1),
                PaikkaTietoEnum("liito_orava_aluetyyppi", "Elinalue", 2),
                PaikkaTietoEnum("luontotieto_mittaustyyppi", "GPS", 10),
                PaikkaTietoEnum("luontotieto_mittaustyyppi", "Muu", 0),
            )

        GpkgReader(file, TableDefinition.LIITO_ORAVA_ALUEET, validEnums).use { reader ->
            val feature = reader.asSequence().single()

            assertEquals("Ydinalue", feature.columns["aluetyyppi"])
            assertEquals("Muu", feature.columns["tarkkuus"])
        }
    }

    @Test
    fun `reads lepakko_alueet GeoPackage file`() {
        val file = File("src/test/resources/test-data/lepakko_alueet.gpkg")
        val geomHash = mutableSetOf<Int>()
        GpkgReader(file, TableDefinition.LEPAKKO_ALUEET, emptyList()).use { reader ->
            val actual = reader.asSequence().toList()
            assertEquals(150, actual.size)
            for (feat in actual) {
                // Check that all geoms are unique
                val geom = feat.columns["geom"]
                assertFalse(geomHash.contains(geom.hashCode()))
                geomHash.add(geom.hashCode())
            }
        }
    }

    @Test
    fun `throws exception when file does not exist`() {
        val file = File("src/test/resources/test-data/non_existent_file.gpkg")
        assertFailsWith(IOException::class) {
            GpkgReader(file, TableDefinition.LIITO_ORAVA_PISTEET, emptyList()).use { reader ->
                reader.hasNext()
            }
        }
    }

    @Test
    fun `throws exception when file is empty`() {
        val file = File("src/test/resources/test-data/lumo_alueet_empty.gpkg")
        GpkgReader(file, TableDefinition.LUMO_ALUEET, emptyList()).use { reader ->
            assertFalse(reader.hasNext())
        }
    }

    @Test
    fun `throws exception when file is not a valid GeoPackage file`() {
        val file = File("src/test/resources/test-data/broken_file.gpkg")
        assertFailsWith(IOException::class) {
            GpkgReader(file, TableDefinition.LIITO_ORAVA_PISTEET, emptyList()).use { reader ->
                reader.hasNext()
            }
        }
    }

    @Test
    fun `hasNext returns false when there are no more features to read`() {
        val file = File("src/test/resources/test-data/liito_orava_pisteet.gpkg")
        GpkgReader(file, TableDefinition.LIITO_ORAVA_PISTEET, emptyList()).use { reader ->
            while (reader.hasNext()) {
                reader.next()
            }
            assertFalse(reader.hasNext())
        }
    }

    @Test
    fun `next throws exception when there are no more features to read`() {
        val file = File("src/test/resources/test-data/liito_orava_pisteet.gpkg")
        assertFailsWith(NoSuchElementException::class) {
            GpkgReader(file, TableDefinition.LIITO_ORAVA_PISTEET, emptyList()).use { reader ->
                while (reader.hasNext()) {
                    reader.next()
                }
                reader.next()
            }
        }
    }
}
