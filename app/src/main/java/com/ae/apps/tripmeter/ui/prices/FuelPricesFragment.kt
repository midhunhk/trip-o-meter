package com.ae.apps.tripmeter.ui.prices

import androidx.fragment.app.Fragment
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.activities.MainNavigation

/** Placeholder for fuel prices, which is not built (see decision D2 in the 4.0 plan). */
class FuelPricesFragment : Fragment(R.layout.fragment_fuel_prices) {

    override fun onResume() {
        super.onResume()
        (activity as? MainNavigation)?.setFabAction(null)
    }
}
