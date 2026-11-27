package com.ae.apps.tripmeter.activities

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ae.apps.tripmeter.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FuelCalcTest {

    @get:Rule
    val activity = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun calculatesFuelAndPrice() {
        // The app opens on the last used tab
        onView(withId(R.id.action_trip_calc)).perform(click())

        onView(withId(R.id.txtDistance)).perform(clearText(), typeText("100"), closeSoftKeyboard())
        onView(withId(R.id.txtFuelPrice)).perform(clearText(), typeText("70"), closeSoftKeyboard())
        onView(withId(R.id.txtMileage)).perform(clearText(), typeText("20"), closeSoftKeyboard())
        onView(withId(R.id.btnCalculate)).perform(click())

        onView(withId(R.id.lblFuelNeeded)).check(matches(withText("Fuel Needed 5.00")))
        onView(withId(R.id.lblTotalCost)).check(matches(withText("Total Fuel Price 350.00")))
    }
}
