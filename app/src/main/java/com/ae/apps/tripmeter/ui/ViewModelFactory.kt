package com.ae.apps.tripmeter.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ae.apps.tripmeter.TripMeterApp
import com.ae.apps.tripmeter.ui.fuel.FuelCalcViewModel
import com.ae.apps.tripmeter.ui.tripdetails.TripDetailsViewModel
import com.ae.apps.tripmeter.ui.trips.TripsViewModel

/** Creates every ViewModel from the app's [com.ae.apps.tripmeter.AppContainer]. */
object ViewModelFactory {
    val instance: ViewModelProvider.Factory = viewModelFactory {
        initializer { FuelCalcViewModel(container().preferences) }
        initializer { TripsViewModel(container().tripRepository) }
        initializer { TripDetailsViewModel(container().tripRepository, createSavedStateHandle()) }
    }

    private fun androidx.lifecycle.viewmodel.CreationExtras.container() =
        (this[APPLICATION_KEY] as TripMeterApp).container
}
