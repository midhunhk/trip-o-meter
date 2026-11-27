package com.ae.apps.tripmeter.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.TripMeterApp
import com.ae.apps.tripmeter.ui.fuel.FuelCalcFragment
import com.ae.apps.tripmeter.ui.prices.FuelPricesFragment
import com.ae.apps.tripmeter.ui.tripdetails.TripDetailsFragment
import com.ae.apps.tripmeter.ui.trips.TripsListFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

/** Hosts the bottom navigation tabs and the trip details screen. */
class MainActivity :
    AppCompatActivity(),
    MainNavigation {

    private enum class Tab(@IdRes val menuId: Int, @StringRes val title: Int) {
        CALC(R.id.action_trip_calc, R.string.app_name),
        PRICES(R.id.action_fuel_price, R.string.menu_fuel_price),
        TRIPS(R.id.action_trip_expenses, R.string.menu_trip_expenses);

        fun newFragment(): Fragment = when (this) {
            CALC -> FuelCalcFragment()
            PRICES -> FuelPricesFragment()
            TRIPS -> TripsListFragment()
        }

        companion object {
            fun ofMenuId(menuId: Int) = entries.firstOrNull { it.menuId == menuId }
        }
    }

    private val preferences by lazy { (application as TripMeterApp).container.preferences }
    private lateinit var fab: View
    private var fabAction: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Replace the splash theme
        setTheme(R.style.AppTheme_NoActionBar)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setSupportActionBar(findViewById<Toolbar>(R.id.toolbar))

        fab = findViewById(R.id.fab)
        fab.setOnClickListener { fabAction?.invoke() }

        val navigation = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        if (savedInstanceState == null) {
            val tab = Tab.entries.firstOrNull { it.name == preferences.lastTab } ?: Tab.CALC
            navigation.selectedItemId = tab.menuId
            showTab(tab)
        }
        navigation.setOnItemSelectedListener { item ->
            Tab.ofMenuId(item.itemId)?.let { showTab(it) }
            true
        }
        navigation.setOnItemReselectedListener { item ->
            // Reselecting the trips tab while a trip is open goes back to the list
            if (item.itemId == R.id.action_trip_expenses) popTripDetails()
        }
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        // Fragments are restored by the FragmentManager, and the bottom navigation restores its
        // selected tab here (after onCreate); only the title needs setting again
        val navigation = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        Tab.ofMenuId(navigation.selectedItemId)?.let { supportActionBar?.setTitle(it.title) }
    }

    private fun showTab(tab: Tab) {
        popTripDetails()
        supportActionBar?.setTitle(tab.title)
        preferences.lastTab = tab.name
        supportFragmentManager.commit { replace(R.id.fragment_container, tab.newFragment()) }
    }

    private fun popTripDetails() {
        supportFragmentManager.popBackStack(
            BACK_STACK_TRIP,
            FragmentManager.POP_BACK_STACK_INCLUSIVE
        )
    }

    override fun showTripDetails(tripId: Long) {
        supportFragmentManager.commit {
            replace(R.id.fragment_container, TripDetailsFragment.newInstance(tripId))
            addToBackStack(BACK_STACK_TRIP)
        }
    }

    override fun setFabAction(action: (() -> Unit)?) {
        fabAction = action
        fab.visibility = if (action == null) View.INVISIBLE else View.VISIBLE
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_about) {
            startActivity(Intent(this, AboutActivity::class.java))
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private companion object {
        const val BACK_STACK_TRIP = "trip_details"
    }
}

/** What the screens hosted by [MainActivity] can ask of it. */
interface MainNavigation {
    fun showTripDetails(tripId: Long)

    /** Shows the floating action button running [action], or hides it when null. */
    fun setFabAction(action: (() -> Unit)?)
}
