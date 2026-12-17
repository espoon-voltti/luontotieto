// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto.domain

import fi.espoo.paikkatieto.domain.IndicatorPriority.PRIMARY
import fi.espoo.paikkatieto.domain.IndicatorPriority.SECONDARY
import java.math.BigDecimal
import java.math.RoundingMode

enum class IndicatorPriority(val weight: Int) {
    PRIMARY(2),
    SECONDARY(1),
}

val ECOLOGICAL_STATE_INDICATORS =
    listOf(
        "vesikasvillisuus",
        "hydromorfologia",
        "pohjaelaimisto",
        "valuma_alueen_tila",
        "kasvillisuus",
        "vedenpinta",
        "umpeenkasvu",
        "jarvet_lahivyohyke",
        "lammet_lahivyohyke",
        "vieraslajit",
        "vesirakentaminen",
        "lahdevaikutteinen_pa",
        "ihmistoiminta",
        "antoisuus",
        "purkaumien_sijainti",
        "pintavesivaikutus",
        "lahiymparisto",
        "rakennepiirteet",
        "saannostely",
        "esteettomyys",
        "virtavedet_lahivyohyke",
        "rakentaminen",
        "vesitalous",
        "suhde_ymparistoon",
        "muu_ihmisvaikutus",
        "puusto",
        "lahopuu",
        "kehitysluokka",
        "jareat_puut",
        "metsat_tulvaolosuhteet",
        "karut_morfologia",
        "ravinteiset_morfologia",
        "vaatelias_lajisto",
        "varjostus",
        "koko_ja_vaihtelevuus",
        "perinnemaisemaluokka",
        "huom_lajisto",
        "rehevoityminen",
        "niitto_laidunnus",
        "tulvaniityt_tulvaolosuhteet",
        "rantaniityt_tulvaolosuhteet",
    )

private val INDICATOR_WEIGHTS_BY_ASSESSMENT_TYPE: Map<String, Map<String, IndicatorPriority>> =
    mapOf(
        "3.3.1" to
            mapOf(
                "vesikasvillisuus" to SECONDARY,
                "hydromorfologia" to SECONDARY,
                "pohjaelaimisto" to SECONDARY,
                "valuma_alueen_tila" to SECONDARY,
            ),
        "3.3.2" to
            mapOf(
                "valuma_alueen_tila" to PRIMARY,
                "kasvillisuus" to PRIMARY,
                "vedenpinta" to PRIMARY,
                "umpeenkasvu" to PRIMARY,
                "jarvet_lahivyohyke" to SECONDARY,
                "lammet_lahivyohyke" to PRIMARY,
                "vieraslajit" to PRIMARY,
                "vesirakentaminen" to SECONDARY,
            ),
        "4.3.1" to
            mapOf(
                "lahdevaikutteinen_pa" to PRIMARY,
                "ihmistoiminta" to SECONDARY,
                "antoisuus" to SECONDARY,
                "purkaumien_sijainti" to SECONDARY,
                "pintavesivaikutus" to SECONDARY,
                "lahiymparisto" to SECONDARY,
            ),
        "5.3.1" to
            mapOf(
                "valuma_alueen_tila" to PRIMARY,
                "kasvillisuus" to SECONDARY,
                "rakennepiirteet" to PRIMARY,
                "saannostely" to SECONDARY,
                "esteettomyys" to SECONDARY,
                "virtavedet_lahivyohyke" to SECONDARY,
            ),
        "6.3.1" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "vedenpinta" to PRIMARY,
                "vieraslajit" to SECONDARY,
                "rakentaminen" to PRIMARY,
            ),
        "7.3.1" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "umpeenkasvu" to PRIMARY,
                "vesitalous" to PRIMARY,
                "suhde_ymparistoon" to PRIMARY,
                "muu_ihmisvaikutus" to SECONDARY,
            ),
        "7.3.2" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "vesitalous" to PRIMARY,
                "suhde_ymparistoon" to PRIMARY,
                "muu_ihmisvaikutus" to SECONDARY,
                "puusto" to PRIMARY,
                "lahopuu" to SECONDARY,
            ),
        "8.3.1" to
            mapOf(
                "kasvillisuus" to SECONDARY,
                "vieraslajit" to SECONDARY,
                "muu_ihmisvaikutus" to SECONDARY,
                "puusto" to PRIMARY,
                "lahopuu" to PRIMARY,
                "kehitysluokka" to PRIMARY,
                "jareat_puut" to SECONDARY,
            ),
        "8.3.2" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "vieraslajit" to SECONDARY,
                "vesitalous" to SECONDARY,
                "muu_ihmisvaikutus" to SECONDARY,
                "puusto" to PRIMARY,
                "lahopuu" to PRIMARY,
                "kehitysluokka" to PRIMARY,
                "jareat_puut" to SECONDARY,
            ),
        "8.3.3" to
            mapOf(
                "kasvillisuus" to SECONDARY,
                "vieraslajit" to SECONDARY,
                "muu_ihmisvaikutus" to SECONDARY,
                "puusto" to PRIMARY,
                "lahopuu" to PRIMARY,
                "kehitysluokka" to PRIMARY,
                "jareat_puut" to SECONDARY,
            ),
        "8.3.4" to
            mapOf(
                "kasvillisuus" to SECONDARY,
                "vieraslajit" to SECONDARY,
                "muu_ihmisvaikutus" to SECONDARY,
                "puusto" to PRIMARY,
                "lahopuu" to PRIMARY,
                "kehitysluokka" to PRIMARY,
                "jareat_puut" to SECONDARY,
                "metsat_tulvaolosuhteet" to PRIMARY,
            ),
        "9.3.1" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "muu_ihmisvaikutus" to SECONDARY,
                "puusto" to SECONDARY,
                "karut_morfologia" to PRIMARY,
                "ravinteiset_morfologia" to SECONDARY,
                "vaatelias_lajisto" to PRIMARY,
            ),
        "9.3.2" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "puusto" to SECONDARY,
                "karut_morfologia" to PRIMARY,
                "ravinteiset_morfologia" to SECONDARY,
                "vaatelias_lajisto" to PRIMARY,
                "varjostus" to PRIMARY,
            ),
        "9.3.3" to
            mapOf(
                "vaatelias_lajisto" to PRIMARY,
                "koko_ja_vaihtelevuus" to SECONDARY,
            ),
        "10.3.1" to mapOf("perinnemaisemaluokka" to SECONDARY),
        "10.3.2" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "umpeenkasvu" to SECONDARY,
                "vieraslajit" to SECONDARY,
                "huom_lajisto" to PRIMARY,
                "rehevoityminen" to PRIMARY,
                "niitto_laidunnus" to SECONDARY,
            ),
        "10.3.3" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "umpeenkasvu" to SECONDARY,
                "vieraslajit" to SECONDARY,
                "puusto" to PRIMARY,
                "huom_lajisto" to PRIMARY,
                "rehevoityminen" to PRIMARY,
                "niitto_laidunnus" to SECONDARY,
            ),
        "10.3.4" to
            mapOf(
                "kasvillisuus" to PRIMARY,
                "umpeenkasvu" to SECONDARY,
                "vieraslajit" to SECONDARY,
                "huom_lajisto" to PRIMARY,
                "rehevoityminen" to PRIMARY,
                "niitto_laidunnus" to SECONDARY,
                "tulvaniityt_tulvaolosuhteet" to PRIMARY,
                "rantaniityt_tulvaolosuhteet" to SECONDARY,
            ),
    )

/**
 * The indicator set of habitat types, following "Luontotyyppien ekologisen tilan arviointi
 * ekologisessa kompensaatiossa" (Syke 2025) whose sections the codes are. Indicators that the guide
 * assesses only for some of the habitat types are optional. Of alternative indicators, exactly one
 * is assessed.
 */
data class EcologicalStateAssessmentType(
    val code: String,
    val habitatTypeCodes: List<String>,
    val indicators: Map<String, IndicatorPriority>,
    val optionalIndicators: Set<String> = emptySet(),
    val alternativeIndicators: Set<String> = emptySet(),
) {
    val requiredIndicators: Set<String> =
        indicators.keys - optionalIndicators - alternativeIndicators

    fun matchingCodeLength(habitatTypeCode: String): Int? =
        habitatTypeCodes
            .filter { habitatTypeCode == it || habitatTypeCode.startsWith("$it.") }
            .maxOfOrNull { it.length }

    fun missingIndicators(assessedIndicators: Set<String>): List<String> {
        val missingAlternative =
            if (
                alternativeIndicators.isNotEmpty() &&
                    (assessedIndicators intersect alternativeIndicators).isEmpty()
            ) {
                listOf(alternativeIndicators.joinToString(" tai "))
            } else {
                emptyList()
            }
        return (requiredIndicators - assessedIndicators).toList() + missingAlternative
    }

    fun unexpectedIndicators(assessedIndicators: Set<String>): List<String> {
        val assessedAlternatives = assessedIndicators intersect alternativeIndicators
        val extraAlternatives =
            if (assessedAlternatives.size > 1) listOf(assessedAlternatives.joinToString(" ja "))
            else emptyList()
        return (assessedIndicators - indicators.keys).toList() + extraAlternatives
    }

    fun fits(assessedIndicators: Set<String>): Boolean =
        missingIndicators(assessedIndicators).isEmpty() &&
            unexpectedIndicators(assessedIndicators).isEmpty()

    fun ecologicalState(indicatorValues: Map<String, Double>): Double {
        val weightedSum =
            indicatorValues.entries.sumOf { (indicator, value) ->
                BigDecimal.valueOf(value) * BigDecimal(indicators.getValue(indicator).weight)
            }
        val totalWeight = indicatorValues.keys.sumOf { indicators.getValue(it).weight }
        return weightedSum.divide(BigDecimal(totalWeight), 1, RoundingMode.HALF_UP).toDouble()
    }
}

private fun assessmentType(
    code: String,
    habitatTypeCodes: List<String>,
    notAssessed: Set<String> = emptySet(),
    optionalIndicators: Set<String> = emptySet(),
    alternativeIndicators: Set<String> = emptySet(),
) =
    EcologicalStateAssessmentType(
        code = code,
        habitatTypeCodes = habitatTypeCodes,
        indicators = INDICATOR_WEIGHTS_BY_ASSESSMENT_TYPE.getValue(code) - notAssessed,
        optionalIndicators = optionalIndicators,
        alternativeIndicators = alternativeIndicators,
    )

private val SUOT = (1..10).map { "S%02d".format(it) }
private val KALKKI_JA_SERPENTIINIJYRKANTEET = listOf("K02.06", "K02.07", "K03.03", "K03.04")
private val MUUT_JYRKANTEET =
    listOf("K01.06", "K01.07", "K01.08", "K01.09", "K01.15", "K01.16", "K01.17", "K06")
private val KALLIOIDEN_MORFOLOGIA = setOf("karut_morfologia", "ravinteiset_morfologia")
private val PERINNEBIOTOOPIT = (1..12).map { "P%02d".format(it) }

val ECOLOGICAL_STATE_ASSESSMENT_TYPES =
    listOf(
        assessmentType("3.3.1", listOf("V01"), optionalIndicators = setOf("pohjaelaimisto")),
        assessmentType("3.3.2", listOf("V01"), notAssessed = setOf("lammet_lahivyohyke")),
        assessmentType("3.3.2", listOf("V02"), notAssessed = setOf("jarvet_lahivyohyke")),
        assessmentType("4.3.1", listOf("V03")),
        assessmentType("5.3.1", listOf("V04")),
        assessmentType("6.3.1", listOf("V05")),
        assessmentType("7.3.1", SUOT),
        assessmentType("7.3.2", SUOT),
        assessmentType(
            "8.3.1",
            listOf("M02", "M02.01", "M02.02", "M02.03", "M02.04", "M03", "M03.06", "TK"),
        ),
        assessmentType(
            "8.3.2",
            listOf("M01", "M03", "M03.01", "M03.02", "M03.05"),
            notAssessed = setOf("vesitalous"),
        ),
        assessmentType("8.3.2", listOf("M01.02.05", "M01.02.06")),
        assessmentType("8.3.3", listOf("M02", "M02.05", "M03", "M03.04", "TK")),
        assessmentType("8.3.4", listOf("M03", "M03.03")),
        assessmentType(
            "9.3.1",
            listOf("K01", "K04", "K06"),
            notAssessed = setOf("vaatelias_lajisto"),
            optionalIndicators = setOf("puusto"),
            alternativeIndicators = KALLIOIDEN_MORFOLOGIA,
        ),
        assessmentType(
            "9.3.1",
            listOf("K02", "K03"),
            optionalIndicators = setOf("puusto"),
            alternativeIndicators = KALLIOIDEN_MORFOLOGIA,
        ),
        assessmentType(
            "9.3.2",
            MUUT_JYRKANTEET,
            notAssessed = setOf("vaatelias_lajisto"),
            optionalIndicators = setOf("puusto", "varjostus"),
            alternativeIndicators = KALLIOIDEN_MORFOLOGIA,
        ),
        assessmentType(
            "9.3.2",
            KALKKI_JA_SERPENTIINIJYRKANTEET,
            optionalIndicators = setOf("puusto", "varjostus"),
            alternativeIndicators = KALLIOIDEN_MORFOLOGIA,
        ),
        assessmentType("9.3.3", listOf("K05"), notAssessed = setOf("vaatelias_lajisto")),
        assessmentType("9.3.3", listOf("K03.05", "K05.07.02", "K05.08.02", "K05.08.03")),
        assessmentType("10.3.1", PERINNEBIOTOOPIT),
        assessmentType("10.3.2", listOf("P01", "P02", "P03", "P04", "P05", "P07", "P09")),
        assessmentType("10.3.3", listOf("P10", "P11", "P12")),
        assessmentType(
            "10.3.4",
            listOf("P08"),
            notAssessed = setOf("rantaniityt_tulvaolosuhteet"),
        ),
        assessmentType(
            "10.3.4",
            listOf("P06"),
            notAssessed = setOf("tulvaniityt_tulvaolosuhteet"),
        ),
    )

sealed interface EcologicalStateAssessment {
    data class Assessed(val assessmentType: EcologicalStateAssessmentType) :
        EcologicalStateAssessment

    data object NotAssessed : EcologicalStateAssessment

    data class IndicatorsDoNotMatch(
        val assessmentTypeCode: String?,
        val missingIndicators: List<String>,
        val unexpectedIndicators: List<String>,
    ) : EcologicalStateAssessment

    data class AmbiguousAssessmentType(val assessmentTypeCodes: List<String>) :
        EcologicalStateAssessment
}

fun assessEcologicalState(
    habitatTypeCode: String,
    assessedIndicators: Set<String>,
): EcologicalStateAssessment {
    val codeLengths = ECOLOGICAL_STATE_ASSESSMENT_TYPES.associateWith {
        it.matchingCodeLength(habitatTypeCode)
    }
    val longestCode = codeLengths.values.filterNotNull().maxOrNull()
    val candidates = codeLengths.filterValues { it != null && it == longestCode }.keys

    if (candidates.isEmpty()) {
        return if (assessedIndicators.isEmpty()) {
            EcologicalStateAssessment.NotAssessed
        } else {
            EcologicalStateAssessment.IndicatorsDoNotMatch(
                null,
                emptyList(),
                assessedIndicators.toList(),
            )
        }
    }

    val fitting = candidates.filter { it.fits(assessedIndicators) }
    val fittingWeights = fitting.distinctBy { type ->
        assessedIndicators.associateWith { type.indicators[it] }
    }
    if (fittingWeights.size == 1) return EcologicalStateAssessment.Assessed(fittingWeights.single())
    if (fittingWeights.size > 1) {
        return EcologicalStateAssessment.AmbiguousAssessmentType(fittingWeights.map { it.code })
    }

    val closest =
        candidates
            .groupBy {
                it.missingIndicators(assessedIndicators).size +
                    it.unexpectedIndicators(assessedIndicators).size
            }
            .minBy { it.key }
            .value
    val closestDifferences = closest.distinctBy {
        it.missingIndicators(assessedIndicators) to it.unexpectedIndicators(assessedIndicators)
    }
    if (closestDifferences.size > 1) {
        return EcologicalStateAssessment.AmbiguousAssessmentType(closestDifferences.map { it.code })
    }
    val assessmentType = closestDifferences.single()
    return EcologicalStateAssessment.IndicatorsDoNotMatch(
        assessmentType.code,
        assessmentType.missingIndicators(assessedIndicators),
        assessmentType.unexpectedIndicators(assessedIndicators),
    )
}
