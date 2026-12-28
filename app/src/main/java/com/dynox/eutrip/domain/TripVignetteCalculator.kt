package com.dynox.eutrip.domain

import androidx.compose.runtime.Immutable

@Immutable
data class CountryVignetteQuote(
    val country: CountryRule,
    val tier: VignetteTier?,
    val multiplier: Int,
    val localTotal: Double,
    val plnTotal: Double,
    val eurTotal: Double,
    val trailerExtraIncluded: Boolean,
)

@Immutable
data class TripVignetteSummary(
    val quotes: List<CountryVignetteQuote>,
    val totalEur: Double,
    val totalPln: Double,
    val hasDistanceTollCountries: Boolean,
)

object TripVignetteCalculator {
    private val DURATION_ORDER = listOf(
        VignetteDuration.ONE_DAY,
        VignetteDuration.TEN_DAYS,
        VignetteDuration.MONTH,
        VignetteDuration.YEAR,
    )

    fun calculate(
        countries: List<CountryRule>,
        selectedCodes: Set<String>,
        requestedDuration: VignetteDuration,
        includeTrailer: Boolean,
        fxToPln: Map<String, Double>,
    ): TripVignetteSummary {
        val eurRate = fxToPln["EUR"] ?: 4.28
        val selected = countries.filter { it.code in selectedCodes }
        val quotes = buildList {
            selected.forEach { country ->
                val vig = country.vignette
                if (vig.tollType == TollType.E_VIGNETTE && vig.tiers.isNotEmpty()) {
                    val chosen = resolveCoveringTier(vig.tiers, requestedDuration)
                    val trailerExtra = includeTrailer && vig.trailerSecondVignette
                    val multiplier = if (trailerExtra) 2 else 1
                    val localTotal = chosen.price * multiplier
                    val localToPln = fxToPln[vig.currency] ?: 1.0
                    val plnTotal = localTotal * localToPln
                    val eurTotal = if (eurRate > 0.0) plnTotal / eurRate else 0.0
                    add(
                        CountryVignetteQuote(
                            country = country,
                            tier = chosen,
                            multiplier = multiplier,
                            localTotal = localTotal,
                            plnTotal = plnTotal,
                            eurTotal = eurTotal,
                            trailerExtraIncluded = trailerExtra,
                        ),
                    )
                }
            }
        }
        return TripVignetteSummary(
            quotes = quotes,
            totalEur = quotes.sumOf { it.eurTotal },
            totalPln = quotes.sumOf { it.plnTotal },
            hasDistanceTollCountries = selected.any { it.vignette.tollType == TollType.DISTANCE },
        )
    }

    /** Picks exact duration if available, otherwise the shortest tier that covers it (e.g., CH annual, SI 7-day). */
    fun resolveCoveringTier(tiers: List<VignetteTier>, requested: VignetteDuration): VignetteTier {
        tiers.firstOrNull { it.duration == requested }?.let { return it }
        val reqIdx = DURATION_ORDER.indexOf(requested).coerceAtLeast(0)
        val sorted = tiers.sortedBy { DURATION_ORDER.indexOf(it.duration).let { idx -> if (idx < 0) Int.MAX_VALUE else idx } }
        return sorted.firstOrNull { DURATION_ORDER.indexOf(it.duration) >= reqIdx } ?: sorted.last()
    }
}
