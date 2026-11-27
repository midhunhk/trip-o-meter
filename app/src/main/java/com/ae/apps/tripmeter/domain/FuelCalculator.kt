package com.ae.apps.tripmeter.domain

/** The fuel needed for a trip and what it costs. */
data class FuelEstimate(val fuelNeeded: Double, val totalCost: Double)

object FuelCalculator {

    /**
     * Estimates the fuel and its cost for [distance] at [mileage] (distance per unit of fuel)
     * and [fuelPrice] per unit of fuel.
     *
     * @return the estimate, or null when [mileage] is not above zero
     */
    fun estimate(distance: Double, fuelPrice: Double, mileage: Double): FuelEstimate? {
        if (mileage <= 0.0) return null
        val fuelNeeded = distance / mileage
        return FuelEstimate(fuelNeeded = fuelNeeded, totalCost = fuelNeeded * fuelPrice)
    }
}
