package com.ae.apps.tripmeter.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.ae.apps.tripmeter.models.Trip;
import com.ae.apps.tripmeter.models.TripExpense;
import com.ae.apps.tripmeter.models.TripMemberShare;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.List;

/**
 * Runs TripExpensesDatabase against a real SQLite database (Robolectric).
 */
@RunWith(RobolectricTestRunner.class)
public class TripExpensesDatabaseTest {

    private TripExpensesDatabase database;

    @Before
    public void setUp() {
        database = new TripExpensesDatabase(RuntimeEnvironment.getApplication());
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void removeTrip_removesOnlyThatTripsExpensesAndShares() {
        String tripA = String.valueOf(database.createTrip(trip("A")));
        String tripB = String.valueOf(database.createTrip(trip("B")));

        // Trip B's expense is created first, so its row id equals trip A's id
        String expenseB = String.valueOf(database.addExpense(expense(tripB, 50f)));
        assertEquals(tripA, expenseB);
        database.addMemberShare(share(tripB, expenseB, "1", 25f));

        String expenseA = String.valueOf(database.addExpense(expense(tripA, 90f)));
        database.addMemberShare(share(tripA, expenseA, "1", 45f));

        database.removeTrip(tripA);

        assertTrue("trip A's expenses are removed", database.getExpensesForTrip(tripA).isEmpty());
        assertTrue("trip A's shares are removed", database.getExpenseShareForTrip(tripA).isEmpty());

        List<TripExpense> remaining = database.getExpensesForTrip(tripB);
        assertEquals("trip B's expense is kept", 1, remaining.size());
        assertEquals(expenseB, remaining.get(0).getId());
        assertEquals(1, database.getExpenseShareForTrip(tripB).size());
    }

    @Test
    public void getTotalTripExpenses_sumsExpensesOfThatTripOnly() {
        String tripA = String.valueOf(database.createTrip(trip("A")));
        String tripB = String.valueOf(database.createTrip(trip("B")));
        database.addExpense(expense(tripA, 10f));
        database.addExpense(expense(tripA, 15.5f));
        database.addExpense(expense(tripB, 100f));

        assertEquals(25.5f, database.getTotalTripExpenses(tripA), 0.001f);
        assertEquals(0f, database.getTotalTripExpenses("999"), 0f);
    }

    @Test
    public void getExpenseShareForTrip_sumsSharesPerMember() {
        String tripId = String.valueOf(database.createTrip(trip("A")));
        database.addMemberShare(share(tripId, "1", "m1", 10f));
        database.addMemberShare(share(tripId, "2", "m1", 5f));
        database.addMemberShare(share(tripId, "1", "m2", -15f));

        List<TripMemberShare> shares = database.getExpenseShareForTrip(tripId);

        assertEquals(2, shares.size());
        for (TripMemberShare share : shares) {
            if ("m1".equals(share.getMemberId())) {
                assertEquals(15f, share.getShare(), 0.001f);
            } else {
                assertEquals(-15f, share.getShare(), 0.001f);
            }
        }
    }

    private static Trip trip(String name) {
        Trip trip = new Trip();
        trip.setName(name);
        trip.setMemberIds("1,2");
        trip.setStartDate(0L);
        return trip;
    }

    private static TripExpense expense(String tripId, float amount) {
        TripExpense expense = new TripExpense();
        expense.setTripId(tripId);
        expense.setAmount(amount);
        expense.setPaidById("1");
        expense.setMemberIds("1,2");
        return expense;
    }

    private static TripMemberShare share(String tripId, String expenseId, String memberId, float amount) {
        TripMemberShare share = new TripMemberShare();
        share.setTripId(tripId);
        share.setExpenseId(expenseId);
        share.setMemberId(memberId);
        share.setShare(amount);
        return share;
    }
}
