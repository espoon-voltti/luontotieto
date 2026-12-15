// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto.domain

import fi.espoo.paikkatieto.domain.IndicatorPriority.PRIMARY
import fi.espoo.paikkatieto.domain.IndicatorPriority.SECONDARY

enum class IndicatorPriority(val weight: Int) {
    PRIMARY(2),
    SECONDARY(1),
}

data class EcologicalStateAssessmentType(
    val code: String,
    val indicators: Map<String, IndicatorPriority>,
)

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

val ECOLOGICAL_STATE_ASSESSMENT_TYPES =
    listOf(
        EcologicalStateAssessmentType(
            code = "3.3.1",
            indicators =
                mapOf(
                    "vesikasvillisuus" to SECONDARY,
                    "hydromorfologia" to SECONDARY,
                    "pohjaelaimisto" to SECONDARY,
                    "valuma_alueen_tila" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "3.3.2",
            indicators =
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
        ),
        EcologicalStateAssessmentType(
            code = "4.3.1",
            indicators =
                mapOf(
                    "lahdevaikutteinen_pa" to PRIMARY,
                    "ihmistoiminta" to SECONDARY,
                    "antoisuus" to SECONDARY,
                    "purkaumien_sijainti" to SECONDARY,
                    "pintavesivaikutus" to SECONDARY,
                    "lahiymparisto" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "5.3.1",
            indicators =
                mapOf(
                    "valuma_alueen_tila" to PRIMARY,
                    "kasvillisuus" to SECONDARY,
                    "rakennepiirteet" to PRIMARY,
                    "saannostely" to SECONDARY,
                    "esteettomyys" to SECONDARY,
                    "virtavedet_lahivyohyke" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "6.3.1",
            indicators =
                mapOf(
                    "kasvillisuus" to PRIMARY,
                    "vedenpinta" to PRIMARY,
                    "vieraslajit" to SECONDARY,
                    "rakentaminen" to PRIMARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "7.3.1",
            indicators =
                mapOf(
                    "kasvillisuus" to PRIMARY,
                    "umpeenkasvu" to PRIMARY,
                    "vesitalous" to PRIMARY,
                    "suhde_ymparistoon" to PRIMARY,
                    "muu_ihmisvaikutus" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "7.3.2",
            indicators =
                mapOf(
                    "kasvillisuus" to PRIMARY,
                    "vesitalous" to PRIMARY,
                    "suhde_ymparistoon" to PRIMARY,
                    "muu_ihmisvaikutus" to SECONDARY,
                    "puusto" to PRIMARY,
                    "lahopuu" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "8.3.1",
            indicators =
                mapOf(
                    "kasvillisuus" to SECONDARY,
                    "vieraslajit" to SECONDARY,
                    "muu_ihmisvaikutus" to SECONDARY,
                    "puusto" to PRIMARY,
                    "lahopuu" to PRIMARY,
                    "kehitysluokka" to PRIMARY,
                    "jareat_puut" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "8.3.2",
            indicators =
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
        ),
        EcologicalStateAssessmentType(
            code = "8.3.3",
            indicators =
                mapOf(
                    "kasvillisuus" to SECONDARY,
                    "vieraslajit" to SECONDARY,
                    "muu_ihmisvaikutus" to SECONDARY,
                    "puusto" to PRIMARY,
                    "lahopuu" to PRIMARY,
                    "kehitysluokka" to PRIMARY,
                    "jareat_puut" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "8.3.4",
            indicators =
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
        ),
        EcologicalStateAssessmentType(
            code = "9.3.1",
            indicators =
                mapOf(
                    "kasvillisuus" to PRIMARY,
                    "muu_ihmisvaikutus" to SECONDARY,
                    "puusto" to SECONDARY,
                    "karut_morfologia" to PRIMARY,
                    "ravinteiset_morfologia" to SECONDARY,
                    "vaatelias_lajisto" to PRIMARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "9.3.2",
            indicators =
                mapOf(
                    "kasvillisuus" to PRIMARY,
                    "puusto" to SECONDARY,
                    "karut_morfologia" to PRIMARY,
                    "ravinteiset_morfologia" to SECONDARY,
                    "vaatelias_lajisto" to PRIMARY,
                    "varjostus" to PRIMARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "9.3.3",
            indicators =
                mapOf(
                    "vaatelias_lajisto" to PRIMARY,
                    "koko_ja_vaihtelevuus" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "10.3.1",
            indicators = mapOf("perinnemaisemaluokka" to SECONDARY),
        ),
        EcologicalStateAssessmentType(
            code = "10.3.2",
            indicators =
                mapOf(
                    "kasvillisuus" to PRIMARY,
                    "umpeenkasvu" to SECONDARY,
                    "vieraslajit" to SECONDARY,
                    "huom_lajisto" to PRIMARY,
                    "rehevoityminen" to PRIMARY,
                    "niitto_laidunnus" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "10.3.3",
            indicators =
                mapOf(
                    "kasvillisuus" to PRIMARY,
                    "umpeenkasvu" to SECONDARY,
                    "vieraslajit" to SECONDARY,
                    "puusto" to PRIMARY,
                    "huom_lajisto" to PRIMARY,
                    "rehevoityminen" to PRIMARY,
                    "niitto_laidunnus" to SECONDARY,
                ),
        ),
        EcologicalStateAssessmentType(
            code = "10.3.4",
            indicators =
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
        ),
    )

fun calculateEcologicalState(indicatorValues: Map<String, Double?>): Double? {
    val assessedValues = indicatorValues.mapNotNull { (indicator, value) ->
        value?.let { indicator to it }
    }
    val assessedIndicators = assessedValues.map { (indicator, _) -> indicator }.toSet()
    val assessmentType =
        ECOLOGICAL_STATE_ASSESSMENT_TYPES.firstOrNull { it.indicators.keys == assessedIndicators }
            ?: return null

    val weightedSum = assessedValues.sumOf { (indicator, value) ->
        assessmentType.indicators.getValue(indicator).weight * value
    }
    val totalWeight = assessmentType.indicators.values.sumOf { it.weight }
    return weightedSum / totalWeight
}

fun calculateEcologicalStateColumns(featureColumns: Map<String, Any?>): Map<String, Any?> =
    mapOf(
        "ekol_tila_automaattinen" to
            calculateEcologicalState(
                ECOLOGICAL_STATE_INDICATORS.associateWith { indicator ->
                    featureColumns[indicator] as Double?
                }
            )
    )
