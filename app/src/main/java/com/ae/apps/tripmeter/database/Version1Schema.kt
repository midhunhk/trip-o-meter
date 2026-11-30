package com.ae.apps.tripmeter.database

import android.provider.BaseColumns

/**
 * Tables and columns of the version 1 database, created by Trip O Meter 2.0 without Room and
 * used until 3.x. Amounts were stored as decimal numbers, members as comma-separated contact ids.
 * Only [Migration1To2] reads these tables, and the migration tests create them.
 */
internal object Version1Schema {

    const val DATABASE_VERSION = 1
    const val DATABASE_NAME = "db_trip_expenses"

    const val TRIPS_MASTER_TABLE = "trips_master"
    const val TRIPS_MASTER_ID = BaseColumns._ID
    const val TRIPS_MASTER_TRIP_NAME = "trip_name"
    const val TRIPS_MASTER_MEMBER_IDS = "trip_member_ids"
    const val TRIPS_MASTER_TRIP_START_DATE = "trip_start_date"
    const val TRIPS_MASTER_TRIP_TOTAL_EXPENSES = "trip_total_expenses"
    const val TRIPS_MASTER_EXPENSES_SETTLED = "trip_expenses_settled"

    const val TRIP_EXPENSE_TABLE = "trip_expense"
    const val TRIP_EXPENSE_ID = BaseColumns._ID
    const val TRIP_EXPENSE_TRIP_ID = "expense_trip_id"
    const val TRIP_EXPENSE_AMOUNT = "expense_amount"
    const val TRIP_EXPENSE_PAID_BY = "expense_paid_by"
    const val TRIP_EXPENSE_MEMBERS = "expense_member_ids"
    const val TRIP_EXPENSE_CATEGORY = "expense_category"
    const val TRIP_EXPENSE_NOTE = "expense_note"

    // What each member owed per expense; not migrated, the splits are worked out again
    const val EXPENSE_SHARE_TABLE = "expense_share"
    const val EXPENSE_SHARE_ID = BaseColumns._ID
    const val EXPENSE_SHARE_TRIP_ID = "expense_trip_id"
    const val EXPENSE_SHARE_MEMBER_ID = "expense_member_id"
    const val EXPENSE_SHARE_EXPENSE_ID = "expense_id"
    const val EXPENSE_SHARE_MEMBER_SHARE = "member_share"

    const val MEMBER_ID_SEPARATOR = ","

    private const val TEXT = " TEXT"
    private const val NUMERIC = " NUMERIC"

    const val TRIPS_MASTER_SQL = "CREATE TABLE " + TRIPS_MASTER_TABLE + " (" +
        TRIPS_MASTER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
        TRIPS_MASTER_TRIP_NAME + TEXT + "," +
        TRIPS_MASTER_MEMBER_IDS + TEXT + "," +
        TRIPS_MASTER_TRIP_START_DATE + " INTEGER " + "," +
        TRIPS_MASTER_TRIP_TOTAL_EXPENSES + NUMERIC + "," +
        TRIPS_MASTER_EXPENSES_SETTLED +
        ")"

    const val TRIP_EXPENSE_SQL = "CREATE TABLE " + TRIP_EXPENSE_TABLE + " (" +
        TRIP_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
        TRIP_EXPENSE_TRIP_ID + TEXT + ", " +
        TRIP_EXPENSE_AMOUNT + NUMERIC + "," +
        TRIP_EXPENSE_PAID_BY + TEXT + "," +
        TRIP_EXPENSE_MEMBERS + TEXT + "," +
        TRIP_EXPENSE_CATEGORY + TEXT + "," +
        TRIP_EXPENSE_NOTE + TEXT +
        ")"

    const val EXPENSE_SHARE_SQL = "CREATE TABLE " + EXPENSE_SHARE_TABLE + " (" +
        EXPENSE_SHARE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
        EXPENSE_SHARE_TRIP_ID + TEXT + "," +
        EXPENSE_SHARE_MEMBER_ID + TEXT + "," +
        EXPENSE_SHARE_EXPENSE_ID + TEXT + "," +
        EXPENSE_SHARE_MEMBER_SHARE + NUMERIC +
        ")"
}
