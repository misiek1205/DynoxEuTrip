package com.dynox.eutrip.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class TripVignetteCalculatorTest {
    private lateinit var catalog: EuTripCatalog

    @Before
    fun setUp() {
        val raw = File("src/main/assets/eu_trip_catalog.json").readText()
        catalog = EuTripCatalogParser.parse(raw)
    }

    @Test
    fun calculatesCzAtSiHrTenDayRouteInEurAndPln() {
        val summary = TripVignetteCalculator.calculate(
            countries = catalog.countries,
            selectedCodes = setOf("CZ", "AT", "SI", "HR"),
            requestedDuration = VignetteDuration.TEN_DAYS,
            includeTrailer = false,
            fxToPln = catalog.fxToPln,
        )

        // HR is distance toll, so only CZ, AT, SI produce vignette quotes
        assertEquals(3, summary.quotes.size)
        assertTrue(summary.hasDistanceTollCountries)
        // CZ 300 * 0.172 = 51.60 PLN, AT 12.80 * 4.28 = 54.784 PLN, SI 16.00 * 4.28 = 68.48 PLN => 174.864 PLN
        assertEquals(174.864, summary.totalPln, 0.01)
        assertEquals(174.864 / 4.28, summary.totalEur, 0.01)
    }

    @Test
    fun appliesSwissSecondVignetteWhenTrailerEnabled() {
        val withoutTrailer = TripVignetteCalculator.calculate(
            countries = catalog.countries,
            selectedCodes = setOf("CH"),
            requestedDuration = VignetteDuration.TEN_DAYS,
            includeTrailer = false,
            fxToPln = catalog.fxToPln,
        )
        val withTrailer = TripVignetteCalculator.calculate(
            countries = catalog.countries,
            selectedCodes = setOf("CH"),
            requestedDuration = VignetteDuration.TEN_DAYS,
            includeTrailer = true,
            fxToPln = catalog.fxToPln,
        )

        assertEquals(1, withoutTrailer.quotes.size)
        assertEquals(VignetteDuration.YEAR, withoutTrailer.quotes.first().tier?.duration)
        assertEquals(40.0, withoutTrailer.quotes.first().localTotal, 0.001)
        assertFalse(withoutTrailer.quotes.first().trailerExtraIncluded)

        assertEquals(2, withTrailer.quotes.first().multiplier)
        assertEquals(80.0, withTrailer.quotes.first().localTotal, 0.001)
        assertTrue(withTrailer.quotes.first().trailerExtraIncluded)
        assertEquals(withoutTrailer.totalPln * 2, withTrailer.totalPln, 0.01)
    }

    @Test
    fun returnsEmptyQuotesForFreeCountries() {
        val summary = TripVignetteCalculator.calculate(
            countries = catalog.countries,
            selectedCodes = setOf("DE", "NL", "PL"),
            requestedDuration = VignetteDuration.MONTH,
            includeTrailer = true,
            fxToPln = catalog.fxToPln,
        )

        assertTrue(summary.quotes.isEmpty())
        assertEquals(0.0, summary.totalEur, 0.001)
        assertEquals(0.0, summary.totalPln, 0.001)
        assertTrue(summary.hasDistanceTollCountries) // PL has concession distance tolls
    }
}
