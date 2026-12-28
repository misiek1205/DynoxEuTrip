package com.dynox.eutrip.domain

import androidx.compose.runtime.Immutable

@Immutable
data class SpeedFineResult(
    val bracket: SpeedFineBracket,
    val appliedFinePln: Int,
    val recidivismApplied: Boolean,
    val points: Int,
    val licenseSuspended3Months: Boolean,
)

object PolishFinesCalculator {
    fun evaluate(
        brackets: List<SpeedFineBracket>,
        selectedBracketId: String,
        isRecidivism: Boolean,
        isBuiltUpOrSingleCarriageway: Boolean,
    ): SpeedFineResult {
        val bracket = brackets.firstOrNull { it.id == selectedBracketId } ?: brackets.first()
        val recidivismPln = bracket.recidivismPln
        val recidivismApplied = isRecidivism && recidivismPln != null
        val fine = if (recidivismApplied && recidivismPln != null) recidivismPln else bracket.finePln
        val suspended = isBuiltUpOrSingleCarriageway && bracket.licenseLossRisk
        return SpeedFineResult(
            bracket = bracket,
            appliedFinePln = fine,
            recidivismApplied = recidivismApplied,
            points = bracket.points,
            licenseSuspended3Months = suspended,
        )
    }
}
