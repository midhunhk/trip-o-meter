package com.ae.apps.tripmeter.ui.fuel

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.activities.MainNavigation
import com.ae.apps.tripmeter.ui.ViewModelFactory
import java.util.Locale
import kotlinx.coroutines.launch

/** Calculates the fuel and fuel cost of a trip. */
class FuelCalcFragment : Fragment(R.layout.fragment_fuel_calc) {

    private val viewModel: FuelCalcViewModel by viewModels { ViewModelFactory.instance }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val distance = view.findViewById<EditText>(R.id.txtDistance)
        val fuelPrice = view.findViewById<EditText>(R.id.txtFuelPrice)
        val mileage = view.findViewById<EditText>(R.id.txtMileage)
        val fuelNeeded = view.findViewById<TextView>(R.id.lblFuelNeeded)
        val totalCost = view.findViewById<TextView>(R.id.lblTotalCost)

        // Typed values are restored by the views themselves after a configuration change
        if (savedInstanceState == null) {
            viewModel.savedFuelPrice?.let(fuelPrice::setText)
            viewModel.savedMileage?.let(mileage::setText)
        }

        view.findViewById<Button>(R.id.btnCalculate).setOnClickListener {
            val error = viewModel.calculate(distance.text, fuelPrice.text, mileage.text)
            if (error != null) Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.estimate.collect { estimate ->
                    fuelNeeded.text = getString(
                        R.string.str_total_fuel_needed,
                        estimate?.let { format(it.fuelNeeded) }.orEmpty()
                    )
                    totalCost.text = getString(
                        R.string.str_total_fuel_price,
                        estimate?.let { format(it.totalCost) }.orEmpty()
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainNavigation)?.setFabAction(null)
    }

    private fun format(value: Double) = String.format(Locale.getDefault(), "%.2f", value)
}
