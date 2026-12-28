package com.dynox.eutrip.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class PolishFinesCalculatorTest {
    private lateinit var brackets: List<SpeedFineBracket>

    @Before
    fun setUp() {
        val raw = File("src/main/assets/eu_trip_catalog.json").readText()
        brackets = EuTripCatalogParser.parse(raw).polishSpeedFines
    }

    @Test
    fun under10KmhNeverTriggersRecidivismOrSuspension() {
        val res = PolishFinesCalculator.evaluate(brackets, "u10", isRecidivism = true, isBuiltUpOrSingleCarriageway = true)
        assertEquals(50, res.appliedFinePln)
        assertEquals(1, res.points)
        assertFalse(res.recidivismApplied)
        assertFalse(res.licenseSuspended3Months)
    }

    @Test
    fun thirtyOneToFortyDoublesUnderRecidivism() {
        val base = PolishFinesCalculator.evaluate(brackets, "u40", isRecidivism = false, isBuiltUpOrSingleCarriageway = true)
        val rec = PolishFinesCalculator.evaluate(brackets, "u40", isRecidivism = true, isBuiltUpOrSingleCarriageway = true)
        assertEquals(800, base.appliedFinePln)
        assertEquals(1600, rec.appliedFinePln)
        assertTrue(rec.recidivismApplied)
        assertEquals(9, rec.points)
        assertFalse(rec.licenseSuspended3Months)
    }

    @Test
    fun over50Triggers3MonthSuspensionOnlyInBuiltUpOrSingleCarriageway() {
        val urban = PolishFinesCalculator.evaluate(brackets, "o70", isRecidivism = true, isBuiltUpOrSingleCarriageway = true)
        val motorway = PolishFinesCalculator.evaluate(brackets, "o70", isRecidivism = true, isBuiltUpOrSingleCarriageway = false)
        assertEquals(5000, urban.appliedFinePln)
        assertEquals(15, urban.points)
        assertTrue(urban.licenseSuspended3Months)
        assertFalse(motorway.licenseSuspended3Months)
    }
}
