package com.ae.apps.tripmeter.ui.fuel

import android.content.Context
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.data.AppPreferences
import com.ae.apps.tripmeter.domain.FuelEstimate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FuelCalcViewModelTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val preferences = AppPreferences(context)
    private val viewModel = FuelCalcViewModel(preferences)

    @Test
    fun calculate_updatesEstimateAndRemembersPriceAndMileage() {
        assertNull(viewModel.calculate("250", "100", "20"))

        assertEquals(FuelEstimate(fuelNeeded = 12.5, totalCost = 1250.0), viewModel.estimate.value)
        assertEquals("100.0", viewModel.savedFuelPrice)
        assertEquals("20.0", viewModel.savedMileage)
    }

    @Test
    fun calculate_errors() {
        assertEquals(R.string.str_error_empty_inputs, viewModel.calculate("", "100", "20"))
        assertEquals(R.string.str_error_invalid_number, viewModel.calculate(".", "100", "20"))
        assertEquals(R.string.str_error_no_mileage, viewModel.calculate("250", "100", "0"))
        assertNull(viewModel.estimate.value)
        assertNull(viewModel.savedFuelPrice)
    }

    @Test
    fun savedValues_readFromTheFileEarlierVersionsUsed() {
        context.getSharedPreferences(context.packageName + "_preferences", Context.MODE_PRIVATE)
            .edit()
            .putString("pref_key_fuel_price", "101.5")
            .putString("pref_key_mileage", "18.0")
            .commit()

        assertEquals("101.5", viewModel.savedFuelPrice)
        assertEquals("18.0", viewModel.savedMileage)
    }
}
