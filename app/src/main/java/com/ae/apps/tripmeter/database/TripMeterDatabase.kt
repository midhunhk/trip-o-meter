package com.ae.apps.tripmeter.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Trips, members, expenses and their splits.
 *
 * Version 1 was created by Trip O Meter 2.0 without Room (see [Version1Schema]); version 2 is the
 * first Room version and [Migration1To2] converts the data.
 */
@Database(
    entities = [
        TripEntity::class,
        MemberEntity::class,
        ExpenseEntity::class,
        ExpenseSplitEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class TripMeterDatabase : RoomDatabase() {

    abstract fun tripDao(): TripDao

    companion object {
        /** The file name used since version 1. */
        const val NAME = "db_trip_expenses"

        fun build(context: Context, migration: Migration1To2): TripMeterDatabase =
            Room.databaseBuilder(context.applicationContext, TripMeterDatabase::class.java, NAME)
                .addMigrations(migration)
                .build()
    }
}
