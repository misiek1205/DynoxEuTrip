package com.dynox.eutrip.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EuTripCatalogParserTest {
    private val forbiddenBrokers = listOf("vintrica.com", "tollhopper.com", "autopay.pl", "wintic", "vignettes.eu")

    @Test
    fun parsesRealAssetCatalogWith12CountriesAndOfficialHttpsLinks() {
        val raw = File("src/main/assets/eu_trip_catalog.json").readText()
        val catalog = EuTripCatalogParser.parse(raw)

        assertEquals("2026.12", catalog.catalogVersion)
        assertEquals(12, catalog.countries.size)
        assertEquals(10, catalog.polishSpeedFines.size)
        assertEquals(6, catalog.polishCommonOffenses.size)
        assertTrue(catalog.yourEuropeUrl.startsWith("https://"))
        assertTrue(catalog.polishPointsUrl.startsWith("https://"))

        val expectedCodes = setOf("PL", "DE", "CZ", "SK", "AT", "HR", "IT", "FR", "CH", "SI", "HU", "NL")
        assertEquals(expectedCodes, catalog.countries.map { it.code }.toSet())

        catalog.countries.forEach { country ->
            assertTrue("${country.code} rules URL must be HTTPS", country.rulesSourceUrl.startsWith("https://"))
            assertTrue("${country.code} vignette URL must be HTTPS", country.vignette.officialUrl.startsWith("https://"))
            forbiddenBrokers.forEach { broker ->
                assertFalse(
                    "${country.code} must not reference broker $broker",
                    country.vignette.officialUrl.lowercase().contains(broker),
                )
            }
            assertTrue("${country.code} must have PL/EN/DE names", country.namePl.isNotBlank() && country.nameEn.isNotBlank() && country.nameDe.isNotBlank())
        }
    }
}
