// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto

import fi.espoo.paikkatieto.domain.ECOLOGICAL_STATE_ASSESSMENT_TYPES
import fi.espoo.paikkatieto.domain.ECOLOGICAL_STATE_INDICATORS
import fi.espoo.paikkatieto.domain.calculateEcologicalState
import fi.espoo.paikkatieto.domain.calculateEcologicalStateColumns
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EcologicalStateTest {
    private val tolerance = 1e-9

    @Test
    fun `secondary indicators alone are averaged`() {
        val ecologicalState =
            calculateEcologicalState(
                mapOf(
                    "vesikasvillisuus" to 1.0,
                    "hydromorfologia" to 0.5,
                    "pohjaelaimisto" to 0.25,
                    "valuma_alueen_tila" to 0.25,
                )
            )

        assertEquals(0.5, ecologicalState!!, tolerance)
    }

    @Test
    fun `primary indicators count double`() {
        val ecologicalState =
            calculateEcologicalState(
                mapOf("vaatelias_lajisto" to 0.75, "koko_ja_vaihtelevuus" to 0.25)
            )

        assertEquals((2 * 0.75 + 0.25) / (2 * 1 + 1), ecologicalState!!, tolerance)
    }

    @Test
    fun `indicators left empty are ignored when choosing the assessment type`() {
        val ecologicalState =
            calculateEcologicalState(
                mapOf("perinnemaisemaluokka" to 0.75, "kasvillisuus" to null, "puusto" to null)
            )

        assertEquals(0.75, ecologicalState!!, tolerance)
    }

    @Test
    fun `nothing is calculated without indicators`() {
        assertNull(calculateEcologicalState(emptyMap()))
    }

    @Test
    fun `nothing is calculated when an indicator of the assessment type is missing`() {
        assertNull(
            calculateEcologicalState(
                mapOf("vesikasvillisuus" to 1.0, "hydromorfologia" to 0.5, "pohjaelaimisto" to 0.25)
            )
        )
    }

    @Test
    fun `nothing is calculated when there is an indicator outside the assessment type`() {
        assertNull(
            calculateEcologicalState(
                mapOf(
                    "vaatelias_lajisto" to 0.75,
                    "koko_ja_vaihtelevuus" to 0.25,
                    "varjostus" to 0.5,
                )
            )
        )
    }

    @Test
    fun `ecological state column is calculated from the indicator columns of a feature`() {
        val featureColumns =
            ECOLOGICAL_STATE_INDICATORS.associateWith<String, Any?> { null } +
                mapOf(
                    "kuvaus" to "Kivikko",
                    "vaatelias_lajisto" to 1.0,
                    "koko_ja_vaihtelevuus" to 0.25,
                )

        assertEquals(
            mapOf("ekol_tila_automaattinen" to 0.75),
            calculateEcologicalStateColumns(featureColumns),
        )
    }

    // The assessment type of a feature is chosen by its indicators alone, so types that share
    // the same indicators must also share the same weights.
    @Test
    fun `assessment types with the same indicators have the same weights`() {
        val weightsByIndicators =
            ECOLOGICAL_STATE_ASSESSMENT_TYPES.groupBy({ it.indicators.keys }, { it.indicators })

        assertTrue(weightsByIndicators.values.all { weights -> weights.distinct().size == 1 })
    }

    @Test
    fun `assessment types use only known indicators`() {
        val usedIndicators =
            ECOLOGICAL_STATE_ASSESSMENT_TYPES.flatMap { it.indicators.keys }.toSet()

        assertEquals(ECOLOGICAL_STATE_INDICATORS.toSet(), usedIndicators)
    }
}
