package com.ae.apps.tripmeter.ui.fuel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.data.AppPreferences
import com.ae.apps.tripmeter.domain.FuelCalculator
import com.ae.apps.tripmeter.domain.FuelEstimate
import com.ae.apps.tripmeter.utils.NumberInputs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FuelCalcViewModel(private val preferences: AppPreferences) : ViewModel() {

    private val _estimate = MutableStateFlow<FuelEstimate?>(null)

    /** The last estimate, kept across configuration changes. */
    val estimate: StateFlow<FuelEstimate?> = _estimate.asStateFlow()

    /** Fuel price and mileage from the last calculation, to pre-fill the inputs. */
    val savedFuelPrice: String? get() = preferences.lastFuelPrice
    val savedMileage: String? get() = preferences.lastMileage

    /**
     * Calculates from the typed values and remembers the fuel price and mileage.
     *
     * @return null on success, else the message to show
     */
    @StringRes
    fun calculate(distance: CharSequence?, fuelPrice: CharSequence?, mileage: CharSequence?): Int? {
        if (distance.isNullOrBlank() || fuelPrice.isNullOrBlank() || mileage.isNullOrBlank()) {
            return R.string.str_error_empty_inputs
        }
        val distanceValue = NumberInputs.parseDecimal(distance)
        val priceValue = NumberInputs.parseDecimal(fuelPrice)
        val mileageValue = NumberInputs.parseDecimal(mileage)
        if (distanceValue == null || priceValue == null || mileageValue == null) {
            return R.string.str_error_invalid_number
        }
        val estimate = FuelCalculator.estimate(distanceValue, priceValue, mileageValue)
            ?: return R.string.str_error_no_mileage

        _estimate.value = estimate
        preferences.lastFuelPrice = priceValue.toString()
        preferences.lastMileage = mileageValue.toString()
        return null
    }
}
