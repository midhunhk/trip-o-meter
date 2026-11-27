package com.ae.apps.tripmeter.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Values the app remembers between launches. Uses the same file and keys as earlier versions
 * (the default shared preferences), so saved values carry over.
 */
class AppPreferences(private val preferences: SharedPreferences) {

    constructor(context: Context) : this(
        context.getSharedPreferences(context.packageName + "_preferences", Context.MODE_PRIVATE)
    )

    /** Last fuel price and mileage used in the calculator, as typed. */
    var lastFuelPrice: String?
        get() = preferences.getString(KEY_FUEL_PRICE, null)
        set(value) = preferences.edit { putString(KEY_FUEL_PRICE, value) }

    var lastMileage: String?
        get() = preferences.getString(KEY_MILEAGE, null)
        set(value) = preferences.edit { putString(KEY_MILEAGE, value) }

    /**
     * Name of the last bottom navigation tab. Earlier versions stored the tab's resource id under
     * another key; resource ids can change between builds, so that value is not read.
     */
    var lastTab: String?
        get() = preferences.getString(KEY_LAST_TAB, null)
        set(value) = preferences.edit { putString(KEY_LAST_TAB, value) }

    private companion object {
        const val KEY_FUEL_PRICE = "pref_key_fuel_price"
        const val KEY_MILEAGE = "pref_key_mileage"
        const val KEY_LAST_TAB = "pref_key_last_tab"
    }
}
