/*
 * MIT License
 * Copyright (c) 2016 Midhun Harikumar
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NON INFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.ae.apps.tripmeter.managers;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.preference.PreferenceManager;
import android.text.TextUtils;
import android.util.Log;

import com.ae.apps.lib.api.contacts.types.ContactInfoFilterOptions;
import com.ae.apps.lib.api.contacts.types.ContactInfoOptions;
import com.ae.apps.lib.common.models.ContactInfo;
import com.ae.apps.tripmeter.R;
import com.ae.apps.tripmeter.database.TripExpensesDatabase;
import com.ae.apps.tripmeter.models.Trip;
import com.ae.apps.tripmeter.models.TripExpense;
import com.ae.apps.tripmeter.models.TripMemberShare;
import com.ae.apps.tripmeter.utils.AppConstants;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages Expenses - interacts with the database and ExpenseContactManager
 */
public class ExpenseManager {

    private static final String MEMBER_ID_SEPARATOR = ",";

    final String TAG = getClass().getSimpleName();

    private static ExpenseManager sInstance;

    private final Resources mResources;

    private final TripExpensesDatabase mExpensesDatabase;

    private final ExpenseContactApiGatewayImpl mContactManager;

    /**
     * Use this method to return an instance of the Expense Manager
     *
     * @param context the context
     * @return an instance of ExpenseManager
     */
    public static ExpenseManager newInstance(final Context context) {
        if (null == sInstance) {
            sInstance = new ExpenseManager(context);
        }
        return sInstance;
    }

    /**
     * Create an instance of ExpenseManager
     *
     * @param context new instance
     */
    private ExpenseManager(final Context context) {
        this(context.getResources(),
                new TripExpensesDatabase(context),
                ExpenseContactApiGatewayImpl.newInstance(context));

        // Fetch all contacts
        mContactManager.initialize(ContactInfoFilterOptions.of(true));
    }

    /**
     * Creates an ExpenseManager with the given dependencies. Used by tests.
     */
    ExpenseManager(final Resources resources,
                   final TripExpensesDatabase expensesDatabase,
                   final ExpenseContactApiGatewayImpl contactManager) {
        mResources = resources;
        mExpensesDatabase = expensesDatabase;
        mContactManager = contactManager;
    }

    //--------------------------------------------------------------------
    // Trip Management
    //--------------------------------------------------------------------

    /**
     * Adds a trip to the database
     *
     * @param trip trip to be added
     * @return trip with tripId
     */
    public Trip addTrip(final Trip trip) {
        long rowId = mExpensesDatabase.createTrip(trip);
        trip.setId(String.valueOf(rowId));
        Log.d(TAG, "Added trip with id " + rowId + " and name " + trip.getName());
        return trip;
    }

    /**
     * Updates a trip
     *
     * @param trip trip to update
     */
    public void updateTrip(final Trip trip){
        mExpensesDatabase.updateTrip(trip);
    }

    /**
     * Delete a trip from the database
     */
    public void deleteTrip(final Trip trip) {
        mExpensesDatabase.removeTrip(String.valueOf(trip.getId()));
    }

    /**
     * Returns a trip with the tripId
     */
    public Trip getTripByTripId(String tripId) {
        return mExpensesDatabase.getTrip(tripId);
    }

    /**
     * Returns all trips
     */
    public List<Trip> getAllTrips() {
        List<Trip> trips = mExpensesDatabase.getAllTrips();
        updateTripsWithContactVos(trips);
        return trips;
    }

    //--------------------------------------------------------------------
    // TripExpense Management
    //--------------------------------------------------------------------

    /**
     * Add an expense
     */
    public TripExpense addExpense(TripExpense tripExpense) {
        long rowId = mExpensesDatabase.addExpense(tripExpense);
        tripExpense.setId(String.valueOf(rowId));

        // Calculate share for each member
        calculateExpenseShares(tripExpense);

        return tripExpense;
    }

    /**
     * Gets a list of Expenses for a trip
     *
     * @param tripId tripId
     * @return list of trips
     */
    public List<TripExpense> getExpensesForTrip(String tripId) {
        return mExpensesDatabase.getExpensesForTrip(tripId);
    }

    /**
     * Get a list of Member Shares for a trip
     *
     * @param tripId tripId
     * @return List of trips
     */
    public List<TripMemberShare> getExpenseShareForTrip(String tripId) {
        List<TripMemberShare> memberShares = mExpensesDatabase.getExpenseShareForTrip(tripId);
        ContactInfo contactInfo;
        BitmapDrawable bitmapDrawable;

        ContactInfoOptions options = new ContactInfoOptions.Builder()
                .includeContactPicture(true)
                .includePhoneDetails(false)
                .defaultContactPicture(com.ae.apps.lib.core.R.drawable.profile_icon_5)
                .filterDuplicatePhoneNumbers(true)
                .build();

        for (TripMemberShare memberShare : memberShares) {
            contactInfo = mContactManager.getContactInfo(memberShare.getMemberId(), options);
            memberShare.setContactInfo(contactInfo);
            bitmapDrawable = new BitmapDrawable(mResources, contactInfo.getPicture() );
            memberShare.setContactPhoto(bitmapDrawable);
        }
        return memberShares;
    }

    public float getTotalTripExpenses(String tripId) {
        return mExpensesDatabase.getTotalTripExpenses(tripId);
    }

    /**
     * Calculate the share for each member for this expense and update the database
     */
    private void calculateExpenseShares(TripExpense tripExpense) {
        float totalExpense = tripExpense.getAmount();
        String contributorId = tripExpense.getPaidById();

        // Each member owes an equal part (positive share)
        Map<String, Float> shares = new LinkedHashMap<>();
        for (String memberId : tripExpense.getMemberIds().split(MEMBER_ID_SEPARATOR)) {
            if (!memberId.trim().isEmpty()) {
                shares.put(memberId.trim(), 0f);
            }
        }
        if (shares.isEmpty() || totalExpense <= 0) {
            return;
        }
        float memberShare = totalExpense / shares.size();
        for (String memberId : shares.keySet()) {
            shares.put(memberId, memberShare);
        }

        // The contributor is owed the whole amount (negative share), whether or not
        // they are one of the members sharing the expense, so the shares sum to zero
        if (null != contributorId && !contributorId.isEmpty()) {
            Float contributorShare = shares.get(contributorId);
            shares.put(contributorId, (null == contributorShare ? 0f : contributorShare) - totalExpense);
        }

        for (Map.Entry<String, Float> entry : shares.entrySet()) {
            TripMemberShare tripMemberShare = new TripMemberShare();
            tripMemberShare.setTripId(tripExpense.getTripId());
            tripMemberShare.setExpenseId(tripExpense.getId());
            tripMemberShare.setMemberId(entry.getKey());
            tripMemberShare.setShare(entry.getValue());
            addExpenseShare(tripMemberShare);
        }
    }

    //--------------------------------------------------------------------
    // TripExpenseShare Management
    //--------------------------------------------------------------------

    /**
     * Add an expense share
     *
     * @param tripExpenseShare share
     * @return share with updated id
     */
    public TripMemberShare addExpenseShare(TripMemberShare tripExpenseShare) {
        long rowId = mExpensesDatabase.addMemberShare(tripExpenseShare);
        tripExpenseShare.setId(String.valueOf(rowId));
        return tripExpenseShare;
    }

    //--------------------------------------------------------------------
    // Profile Management
    //--------------------------------------------------------------------

    /**
     * @param contactId the contactId
     */
    public void saveDefaultProfile(String contactId, Context context) {
        SharedPreferences preferenceManager = PreferenceManager.getDefaultSharedPreferences(context);
        preferenceManager.edit().putString(AppConstants.PREF_KEY_CURRENT_PROFILE, contactId).apply();
    }

    /**
     * Convert memberIds to List of ContactVos
     *
     * @param trips list of trips
     */
    private void updateTripsWithContactVos(final List<Trip> trips) {
        for (Trip trip : trips) {
            trip.getMembers().addAll(mContactManager.getContactsFromIds(trip.getMemberIds()));
        }
    }

    /**
     * Wraps call to ContactManager and returns a ContactVo object
     *
     * @param contactId contact Id
     * @return ContactVo object
     */
    public ContactInfo getContactFromContactId(String contactId) {
        return mContactManager.getContactInfo(contactId);
    }

    /**
     * Wraps call to ContactManager and returns list of ContactVo  from contact ids
     */
    public List<ContactInfo> getContactsFromIds(String contactIds) {
        return mContactManager.getContactsFromIds(contactIds);
    }

    /**
     * Wraps call to ContactManager to read the contact's image
     *
     * @param contactId    the contactId
     * @param defaultImage a default contact image
     */
    public Bitmap getContactPhoto(final String contactId, final Bitmap defaultImage) {
        return mContactManager.getContactInfo(contactId).getPicture();
    }

    /**
     * Gets the contact photo, gives a default if none exists
     */
    public Bitmap getContactPhoto(final String contactId) {
        return mContactManager.getContactInfo(contactId).getPicture();
    }
}
