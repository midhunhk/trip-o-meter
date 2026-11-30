package com.ae.apps.tripmeter

import android.app.Application
import android.content.Context
import com.ae.apps.tripmeter.data.AndroidContactsReader
import com.ae.apps.tripmeter.data.AppPreferences
import com.ae.apps.tripmeter.data.RoomTripRepository
import com.ae.apps.tripmeter.data.TripRepository
import com.ae.apps.tripmeter.database.Migration1To2
import com.ae.apps.tripmeter.database.TripMeterDatabase

class TripMeterApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Creates the app's long-lived objects once. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val preferences by lazy { AppPreferences(appContext) }

    private val contacts by lazy { AndroidContactsReader(appContext) }

    val tripRepository: TripRepository by lazy {
        val migration = Migration1To2(contacts) { position ->
            appContext.getString(R.string.str_member_fallback_name, position)
        }
        // The database is opened, and migrated if needed, on the first query, off the main thread
        RoomTripRepository(TripMeterDatabase.build(appContext, migration).tripDao(), contacts)
    }
}
