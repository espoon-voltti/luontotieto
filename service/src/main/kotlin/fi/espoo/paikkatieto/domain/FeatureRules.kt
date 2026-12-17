// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto.domain

import fi.espoo.paikkatieto.reader.GpkgFeature
import fi.espoo.paikkatieto.reader.GpkgValidationError
import fi.espoo.paikkatieto.reader.GpkgValidationErrorReason
import org.jdbi.v3.core.Handle

interface FeatureRules {
    fun validate(feature: GpkgFeature): List<GpkgValidationError>

    fun calculateColumns(featureColumns: Map<String, Any?>): Map<String, Any?>
}

class EcologicalStateRules(private val habitatTypeCodesByName: Map<String, String>) : FeatureRules {
    override fun validate(feature: GpkgFeature): List<GpkgValidationError> {
        val outOfRange =
            (ECOLOGICAL_STATE_INDICATORS + "ekol_tila").mapNotNull { column ->
                val value = feature.columns[column] as? Double
                if (value != null && value !in 0.0..1.0) {
                    GpkgValidationError(
                        feature.id,
                        column,
                        value,
                        GpkgValidationErrorReason.INVALID_VALUE,
                    )
                } else {
                    null
                }
            }
        val habitatTypeCode =
            habitatTypeCodesByName[feature.columns["luontotyyppi"]] ?: return outOfRange

        return outOfRange +
            when (
                val assessment =
                    assessEcologicalState(habitatTypeCode, assessedIndicators(feature.columns))
            ) {
                is EcologicalStateAssessment.Assessed,
                EcologicalStateAssessment.NotAssessed -> emptyList()

                is EcologicalStateAssessment.IndicatorsDoNotMatch ->
                    assessment.missingIndicators.map {
                        GpkgValidationError(
                            feature.id,
                            it,
                            assessment.assessmentTypeCode,
                            GpkgValidationErrorReason.MISSING_INDICATOR,
                        )
                    } +
                        assessment.unexpectedIndicators.map {
                            GpkgValidationError(
                                feature.id,
                                it,
                                assessment.assessmentTypeCode,
                                GpkgValidationErrorReason.UNEXPECTED_INDICATOR,
                            )
                        }

                is EcologicalStateAssessment.AmbiguousAssessmentType ->
                    listOf(
                        GpkgValidationError(
                            feature.id,
                            "luontotyyppi",
                            assessment.assessmentTypeCodes.joinToString(", "),
                            GpkgValidationErrorReason.AMBIGUOUS_ASSESSMENT_TYPE,
                        )
                    )
            }
    }

    override fun calculateColumns(featureColumns: Map<String, Any?>): Map<String, Any?> {
        val habitatTypeCode = habitatTypeCodesByName[featureColumns["luontotyyppi"]]
        val assessment = habitatTypeCode?.let {
            assessEcologicalState(it, assessedIndicators(featureColumns))
        }
        val ecologicalState =
            (assessment as? EcologicalStateAssessment.Assessed)
                ?.assessmentType
                ?.ecologicalState(indicatorValues(featureColumns))
        return mapOf("ekol_tila_automaattinen" to ecologicalState)
    }

    private fun indicatorValues(featureColumns: Map<String, Any?>): Map<String, Double> =
        ECOLOGICAL_STATE_INDICATORS.mapNotNull { indicator ->
                (featureColumns[indicator] as? Double)?.let { indicator to it }
            }
            .toMap()

    private fun assessedIndicators(featureColumns: Map<String, Any?>): Set<String> =
        indicatorValues(featureColumns).keys
}

fun Handle.getEcologicalStateRules(): EcologicalStateRules =
    EcologicalStateRules(
        createQuery("SELECT nimi, koodi FROM valintalista_ekologinen_tila_luontotyyppi")
            .map { row ->
                row.getColumn("nimi", String::class.java) to
                    row.getColumn("koodi", String::class.java)
            }
            .toMap()
    )
