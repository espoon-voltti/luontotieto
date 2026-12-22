// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto

import fi.espoo.paikkatieto.domain.ECOLOGICAL_STATE_ASSESSMENT_TYPES
import fi.espoo.paikkatieto.domain.ECOLOGICAL_STATE_INDICATORS
import fi.espoo.paikkatieto.domain.EcologicalStateAssessment
import fi.espoo.paikkatieto.domain.EcologicalStateRules
import fi.espoo.paikkatieto.domain.assessEcologicalState
import fi.espoo.paikkatieto.reader.GpkgFeature
import fi.espoo.paikkatieto.reader.GpkgValidationError
import fi.espoo.paikkatieto.reader.GpkgValidationErrorReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EcologicalStateTest {
    private val tuoreKangas =
        mapOf(
            "puusto" to 0.7,
            "lahopuu" to 0.3,
            "kehitysluokka" to 0.7,
            "kasvillisuus" to 0.7,
            "jareat_puut" to 0.8,
            "vieraslajit" to 1.0,
            "muu_ihmisvaikutus" to 0.7,
        )

    private val lampi =
        mapOf(
            "valuma_alueen_tila" to 0.5,
            "kasvillisuus" to 0.5,
            "vedenpinta" to 0.5,
            "umpeenkasvu" to 0.5,
            "vieraslajit" to 0.5,
            "vesirakentaminen" to 0.5,
        )

    private val rules =
        EcologicalStateRules(
            mapOf(
                "Varttuneet havupuuvaltaiset tuoreet kankaat" to "M02.02.02",
                "Tuoreet keskiravinteiset lehdot" to "M01.02.03",
                "Kosteat keskiravinteiset lehdot" to "M01.02.05",
                "Pienet humusjärvet" to "V01.04",
                "Metsälammet" to "V02.03",
                "Karut kalliotierasammalkalliot" to "K01.04",
                "Moreenikivikot" to "K05.06",
                "Haurupohjat" to "I01.01",
                "Metsien erikoistyypit" to "M03",
                "Kalkkisiirtolohkareet" to "K05.08.02",
                "Karut valoisat kalliojyrkänteet" to "K01.06",
            )
        )

    private fun feature(luontotyyppi: String, indicators: Map<String, Double>) =
        GpkgFeature(
            id = "luontotyypit_ekologinen_tila.1",
            columns =
                ECOLOGICAL_STATE_INDICATORS.associateWith<String, Any?> { null } +
                    mapOf("luontotyyppi" to luontotyyppi, "ekol_tila" to 0.5) +
                    indicators,
            errors = emptyList(),
        )

    private fun ecologicalStateOf(luontotyyppi: String, indicators: Map<String, Double>) =
        rules.calculateColumns(feature(luontotyyppi, indicators).columns)["ekol_tila_automaattinen"]

    private fun error(column: String, value: String?, reason: GpkgValidationErrorReason) =
        GpkgValidationError("luontotyypit_ekologinen_tila.1", column, value, reason)

    // The example of the assessment guide: (2 × (0,7 + 0,7 + 0,3) + (0,8 + 0,7 + 1,0 + 0,7)) / 10
    @Test
    fun `ecological state is the weighted average of the indicators rounded to a tenth`() {
        assertEquals(
            0.7,
            ecologicalStateOf("Varttuneet havupuuvaltaiset tuoreet kankaat", tuoreKangas),
        )
    }

    @Test
    fun `the habitat type chooses the weights of the indicators`() {
        val onlyVegetationIsGood = tuoreKangas.mapValues { 0.1 } + ("kasvillisuus" to 1.0)

        assertEquals(
            0.3,
            ecologicalStateOf("Tuoreet keskiravinteiset lehdot", onlyVegetationIsGood),
        )
        assertEquals(
            0.2,
            ecologicalStateOf("Varttuneet havupuuvaltaiset tuoreet kankaat", onlyVegetationIsGood),
        )
    }

    @Test
    fun `vesitalous is assessed only in moist herb-rich forests`() {
        assertEquals(
            listOf(error("vesitalous", "8.3.2", GpkgValidationErrorReason.UNEXPECTED_INDICATOR)),
            rules.validate(
                feature("Tuoreet keskiravinteiset lehdot", tuoreKangas + ("vesitalous" to 1.0))
            ),
        )
        assertEquals(
            listOf(error("vesitalous", "8.3.2", GpkgValidationErrorReason.MISSING_INDICATOR)),
            rules.validate(feature("Kosteat keskiravinteiset lehdot", tuoreKangas)),
        )
    }

    @Test
    fun `a missing indicator is reported and nothing is calculated`() {
        val indicators = tuoreKangas - "lahopuu"

        assertEquals(
            listOf(error("lahopuu", "8.3.1", GpkgValidationErrorReason.MISSING_INDICATOR)),
            rules.validate(feature("Varttuneet havupuuvaltaiset tuoreet kankaat", indicators)),
        )
        assertEquals(
            null,
            ecologicalStateOf("Varttuneet havupuuvaltaiset tuoreet kankaat", indicators),
        )
    }

    @Test
    fun `lakes and ponds assess their own shore zone indicator`() {
        assertEquals(0.5, ecologicalStateOf("Metsälammet", lampi + ("lammet_lahivyohyke" to 0.5)))
        assertEquals(
            0.5,
            ecologicalStateOf("Pienet humusjärvet", lampi + ("jarvet_lahivyohyke" to 0.5)),
        )
        assertEquals(
            listOf(
                error(
                    "jarvet_lahivyohyke",
                    "3.3.2",
                    GpkgValidationErrorReason.UNEXPECTED_INDICATOR,
                ),
                error("lammet_lahivyohyke", "3.3.2", GpkgValidationErrorReason.MISSING_INDICATOR),
            ),
            rules.validate(feature("Metsälammet", lampi + ("jarvet_lahivyohyke" to 0.5))).sortedBy {
                it.column
            },
        )
    }

    @Test
    fun `lakes with the water framework directive classification use its indicators`() {
        val vpd =
            mapOf("vesikasvillisuus" to 0.8, "hydromorfologia" to 0.6, "valuma_alueen_tila" to 0.4)

        assertEquals(0.6, ecologicalStateOf("Pienet humusjärvet", vpd))
    }

    @Test
    fun `an optional indicator counts only when assessed`() {
        val kallio =
            mapOf("kasvillisuus" to 0.5, "muu_ihmisvaikutus" to 0.5, "karut_morfologia" to 0.8)

        assertEquals(0.6, ecologicalStateOf("Karut kalliotierasammalkalliot", kallio))
        assertEquals(
            0.7,
            ecologicalStateOf("Karut kalliotierasammalkalliot", kallio + ("puusto" to 1.0)),
        )
    }

    @Test
    fun `habitat types without an indicator set get no calculated value and take no indicators`() {
        assertEquals(null, ecologicalStateOf("Haurupohjat", emptyMap()))
        assertEquals(emptyList(), rules.validate(feature("Haurupohjat", emptyMap())))
        assertEquals(
            listOf(error("kasvillisuus", null, GpkgValidationErrorReason.UNEXPECTED_INDICATOR)),
            rules.validate(feature("Haurupohjat", mapOf("kasvillisuus" to 0.5))),
        )
    }

    @Test
    fun `values outside 0-1 are invalid`() {
        val feature =
            feature("Moreenikivikot", mapOf("koko_ja_vaihtelevuus" to 7.0)).let {
                it.copy(columns = it.columns + ("ekol_tila" to -0.1))
            }

        assertEquals(
            listOf("koko_ja_vaihtelevuus", "ekol_tila"),
            rules
                .validate(feature)
                .filter { it.reason == GpkgValidationErrorReason.INVALID_VALUE }
                .map { it.column },
        )
    }

    // A main group whose subtypes have different indicator sets cannot be assessed as such
    private val habitatTypeGroupsWithSeveralIndicatorSets = setOf("M03")

    @Test
    fun `each indicator set of a habitat type is recognised from its indicators`() {
        for (assessmentType in ECOLOGICAL_STATE_ASSESSMENT_TYPES) {
            val indicators =
                assessmentType.requiredIndicators + assessmentType.alternativeIndicators.take(1)
            for (habitatTypeCode in
                assessmentType.habitatTypeCodes - habitatTypeGroupsWithSeveralIndicatorSets) {
                assertIs<EcologicalStateAssessment.Assessed>(
                    assessEcologicalState(habitatTypeCode, indicators),
                    "$habitatTypeCode ${assessmentType.code}",
                )
            }
        }
    }

    @Test
    fun `special forest types are assessed only by their subtype`() {
        assertEquals(
            listOf(
                error(
                    "luontotyyppi",
                    "8.3.1, 8.3.2",
                    GpkgValidationErrorReason.AMBIGUOUS_ASSESSMENT_TYPE,
                )
            ),
            rules.validate(feature("Metsien erikoistyypit", tuoreKangas)),
        )
    }

    @Test
    fun `calcareous and serpentine boulder fields assess demanding species`() {
        val kivikko = mapOf("koko_ja_vaihtelevuus" to 0.4)

        assertEquals(
            0.7,
            ecologicalStateOf("Kalkkisiirtolohkareet", kivikko + ("vaatelias_lajisto" to 0.8)),
        )
        assertEquals(
            listOf(
                error("vaatelias_lajisto", "9.3.3", GpkgValidationErrorReason.MISSING_INDICATOR)
            ),
            rules.validate(feature("Kalkkisiirtolohkareet", kivikko)),
        )
    }

    @Test
    fun `rounding is decimal`() {
        val kallio = mapOf("kasvillisuus" to 0.6, "karut_morfologia" to 0.7)

        assertEquals(0.7, ecologicalStateOf("Karut valoisat kalliojyrkänteet", kallio))
    }

    @Test
    fun `assessment types use only known indicators`() {
        val usedIndicators =
            ECOLOGICAL_STATE_ASSESSMENT_TYPES.flatMap { it.indicators.keys }.toSet()

        assertEquals(ECOLOGICAL_STATE_INDICATORS.toSet(), usedIndicators)
    }
}
