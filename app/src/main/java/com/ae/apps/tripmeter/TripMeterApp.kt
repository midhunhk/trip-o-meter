package com.ae.apps.tripmeter

import android.app.Application
import android.content.Context
import com.ae.apps.tripmeter.data.AppPreferences
import com.ae.apps.tripmeter.data.DefaultTripRepository
import com.ae.apps.tripmeter.data.LibContactsSource
import com.ae.apps.tripmeter.data.TripRepository
import com.ae.apps.tripmeter.database.TripExpensesDatabase

class TripMeterApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Creates the app's long-lived objects once. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val preferences by lazy { AppPreferences(appContext) }

    val tripRepository: TripRepository by lazy {
        DefaultTripRepository(
            databaseFactory = { TripExpensesDatabase(appContext) },
            contacts = LibContactsSource(appContext)
        )
    }
}
