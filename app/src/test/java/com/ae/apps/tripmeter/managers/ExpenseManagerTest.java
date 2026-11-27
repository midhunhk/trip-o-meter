package com.ae.apps.tripmeter.managers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.res.Resources;

import com.ae.apps.tripmeter.database.TripExpensesDatabase;
import com.ae.apps.tripmeter.models.TripExpense;
import com.ae.apps.tripmeter.models.TripMemberShare;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tests how ExpenseManager splits an expense into member shares.
 * A positive share is owed by the member; a negative share is owed to the member.
 */
public class ExpenseManagerTest {

    private static final float DELTA = 0.001f;

    private TripExpensesDatabase database;
    private ExpenseManager expenseManager;

    @Before
    public void setUp() {
        database = mock(TripExpensesDatabase.class);
        when(database.addExpense(any())).thenReturn(7L);
        expenseManager = new ExpenseManager(mock(Resources.class), database,
                mock(ExpenseContactApiGatewayImpl.class));
    }

    @Test
    public void addExpense_payerIsAMember_payerIsOwedTheOthersShares() {
        Map<String, Float> shares = sharesFor(expense(300f, "A", "A,B,C"));

        assertEquals(3, shares.size());
        assertEquals(-200f, shares.get("A"), DELTA);
        assertEquals(100f, shares.get("B"), DELTA);
        assertEquals(100f, shares.get("C"), DELTA);
    }

    @Test
    public void addExpense_payerIsNotAMember_payerIsOwedTheWholeAmount() {
        Map<String, Float> shares = sharesFor(expense(300f, "A", "B,C"));

        assertEquals(3, shares.size());
        assertEquals(-300f, shares.get("A"), DELTA);
        assertEquals(150f, shares.get("B"), DELTA);
        assertEquals(150f, shares.get("C"), DELTA);
    }

    @Test
    public void addExpense_sharesAlwaysSumToZero() {
        String[][] cases = {{"A", "A,B,C"}, {"A", "B,C"}, {"B", "A,B"}, {"C", "A"}, {"A", "A"}};
        for (String[] c : cases) {
            database = mock(TripExpensesDatabase.class);
            expenseManager = new ExpenseManager(mock(Resources.class), database,
                    mock(ExpenseContactApiGatewayImpl.class));

            float sum = 0;
            for (float share : sharesFor(expense(100f, c[0], c[1])).values()) {
                sum += share;
            }
            assertEquals("payer " + c[0] + ", members " + c[1], 0f, sum, DELTA);
        }
    }

    @Test
    public void addExpense_onlyMemberIsThePayer_shareIsZero() {
        Map<String, Float> shares = sharesFor(expense(100f, "A", "A"));

        assertEquals(1, shares.size());
        assertEquals(0f, shares.get("A"), DELTA);
    }

    @Test
    public void addExpense_sharesUseTheExpenseAndTripIds() {
        expenseManager.addExpense(expense(100f, "A", "A,B"));

        ArgumentCaptor<TripMemberShare> captor = ArgumentCaptor.forClass(TripMemberShare.class);
        verify(database, atLeast(1)).addMemberShare(captor.capture());
        for (TripMemberShare share : captor.getAllValues()) {
            assertEquals("7", share.getExpenseId());
            assertEquals("trip-1", share.getTripId());
        }
    }

    @Test
    public void addExpense_zeroAmount_noSharesAreStored() {
        expenseManager.addExpense(expense(0f, "A", "A,B"));

        verify(database, never()).addMemberShare(any());
    }

    private Map<String, Float> sharesFor(TripExpense expense) {
        expenseManager.addExpense(expense);

        ArgumentCaptor<TripMemberShare> captor = ArgumentCaptor.forClass(TripMemberShare.class);
        verify(database, atLeast(0)).addMemberShare(captor.capture());
        List<TripMemberShare> stored = captor.getAllValues();

        Map<String, Float> byMember = new HashMap<>();
        for (TripMemberShare share : stored) {
            assertTrue("one share per member", !byMember.containsKey(share.getMemberId()));
            byMember.put(share.getMemberId(), share.getShare());
        }
        return byMember;
    }

    private static TripExpense expense(float amount, String paidBy, String memberIds) {
        TripExpense expense = new TripExpense();
        expense.setTripId("trip-1");
        expense.setAmount(amount);
        expense.setPaidById(paidBy);
        expense.setMemberIds(memberIds);
        return expense;
    }
}
