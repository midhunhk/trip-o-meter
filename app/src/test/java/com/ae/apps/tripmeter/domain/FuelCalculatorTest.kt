package com.ae.apps.tripmeter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FuelCalculatorTest {

    @Test
    fun estimate_fuelAndCost() {
        val estimate = FuelCalculator.estimate(
            distance = 250.0,
            fuelPrice = 100.0,
            mileage = 20.0
        )!!

        assertEquals(12.5, estimate.fuelNeeded, 1e-9)
        assertEquals(1250.0, estimate.totalCost, 1e-9)
    }

    @Test
    fun estimate_zeroDistance_needsNoFuel() {
        val estimate = FuelCalculator.estimate(distance = 0.0, fuelPrice = 100.0, mileage = 15.0)!!

        assertEquals(0.0, estimate.fuelNeeded, 0.0)
        assertEquals(0.0, estimate.totalCost, 0.0)
    }

    @Test
    fun estimate_mileageNotAboveZero_returnsNull() {
        assertNull(FuelCalculator.estimate(distance = 100.0, fuelPrice = 100.0, mileage = 0.0))
        assertNull(FuelCalculator.estimate(distance = 100.0, fuelPrice = 100.0, mileage = -5.0))
    }
}
