package com.ae.apps.tripmeter.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.ae.apps.tripmeter.database.Version1Schema.EXPENSE_SHARE_MEMBER_ID
import com.ae.apps.tripmeter.database.Version1Schema.EXPENSE_SHARE_MEMBER_SHARE
import com.ae.apps.tripmeter.database.Version1Schema.EXPENSE_SHARE_TABLE
import com.ae.apps.tripmeter.database.Version1Schema.EXPENSE_SHARE_TRIP_ID
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_EXPENSES_SETTLED
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_MEMBER_IDS
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_TABLE
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_TRIP_NAME
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_TRIP_START_DATE
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_TRIP_TOTAL_EXPENSES
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_AMOUNT
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_CATEGORY
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_MEMBERS
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_NOTE
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_PAID_BY
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_TABLE
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_TRIP_ID
import com.ae.apps.tripmeter.domain.SplitCalculator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Builds a version 1 database file the way Trip O Meter 3.x wrote it, then opens it with Room,
 * which runs [Migration1To2] and checks the result against the version 2 schema.
 */
@RunWith(RobolectricTestRunner::class)
class Migration1To2Test {

    private val context: Context = RuntimeEnvironment.getApplication()
    private var database: TripMeterDatabase? = null

    // In the fixtures, contacts 11, 12 and 13 are Asha, Ben and Chen

    @Before
    fun setUp() {
        context.deleteDatabase(TripMeterDatabase.NAME)
    }

    @After
    fun tearDown() {
        database?.close()
        context.deleteDatabase(TripMeterDatabase.NAME)
    }

    @Test
    fun tripsMembersAndExpensesAreMigrated() = runBlocking {
        version1 {
            trip("Goa", "11,12,13", startDate = 1000) // id 1
            trip("Ooty", "12, 14", startDate = 2000, settled = true) // id 2
            // Expense id 1
            expense(tripId = 2, amount = 50f, paidBy = "12", members = "12,14", note = "Tea")
            // Expense id 2: Asha paid 300 for Ben and Chen; 3.x did not credit Asha (bug B2)
            expense(tripId = 1, amount = 300f, paidBy = "11", members = "12,13", note = "Hotel")
            share(tripId = 1, memberId = "12", share = 150f)
            share(tripId = 1, memberId = "13", share = 150f)
            expense(
                tripId = 1,
                amount = 100f,
                paidBy = "12",
                members = "11,12,13",
                category = "Food"
            ) // id 3
        }

        val dao = migrate().tripDao()

        val trips = dao.getTrips()
        assertEquals(listOf(1L, 2L), trips.map { it.trip.id })
        assertEquals(TripEntity(1, "Goa", 1000, settled = false), trips[0].trip)
        assertEquals(TripEntity(2, "Ooty", 2000, settled = true), trips[1].trip)

        val goa = trips[0].members.sortedBy { it.id }
        // Version 1 stored only contact ids, so members are named by their place in the trip
        assertEquals(
            listOf("Member 1" to "11", "Member 2" to "12", "Member 3" to "13"),
            goa.map { it.name to it.contactId }
        )
        val ooty = trips[1].members.sortedBy { it.id }
        assertEquals(
            listOf("Member 1" to "12", "Member 2" to "14"),
            ooty.map {
                it.name to
                    it.contactId
            }
        )
        assertTrue("members belong to one trip", goa.none { it.id in ooty.map { o -> o.id } })

        val (asha, ben, chen) = goa.map { it.id }
        val goaExpenses = dao.getExpenses(1)
        assertEquals(listOf(2L, 3L), goaExpenses.map { it.expense.id })
        assertEquals(ExpenseEntity(2, 1, 300_00, asha, "", "Hotel"), goaExpenses[0].expense)
        assertEquals(mapOf(ben to 150_00L, chen to 150_00L), goaExpenses[0].parts())
        assertEquals(ExpenseEntity(3, 1, 100_00, ben, "Food", ""), goaExpenses[1].expense)
        assertEquals(mapOf(asha to 33_34L, ben to 33_33L, chen to 33_33L), goaExpenses[1].parts())

        // Asha is now credited for the hotel
        val balances = SplitCalculator.balances(
            goaExpenses.map {
                SplitCalculator.shares(it.parts(), it.expense.amount, it.expense.paidBy)
            }
        )
        assertEquals(mapOf(ben to 150_00 - 66_67L, chen to 183_33L, asha to -266_66L), balances)

        val ootyExpense = dao.getExpenses(2).single()
        assertEquals(50_00L, ootyExpense.expense.amount)
        assertEquals(ooty.map { it.id to 25_00L }.toMap(), ootyExpense.parts())
    }

    @Test
    fun expensesOfDeletedTripsAreDropped() = runBlocking {
        version1 {
            trip("Goa", "11") // id 1
            // Left behind by bug B1
            expense(tripId = 9, amount = 70f, paidBy = "11", members = "11")
            expense(tripId = 1, amount = 20f, paidBy = "11", members = "11")
        }

        val dao = migrate().tripDao()

        assertEquals(listOf(2L), dao.getExpenses(1).map { it.expense.id })
        assertEquals(1, count("expense"))
    }

    @Test
    fun floatAmountsBecomeMinorUnits() = runBlocking {
        version1 {
            trip("Goa", "11,12,13")
            expense(tripId = 1, amount = 100f / 3, paidBy = "11", members = "11,12,13")
            expense(tripId = 1, amount = 0.1f + 0.2f, paidBy = "11", members = "11")
        }

        val expenses = migrate().tripDao().getExpenses(1)

        assertEquals(listOf(33_33L, 30L), expenses.map { it.expense.amount })
        assertEquals(listOf(33_33L, 30L), expenses.map { it.parts().values.sum() })
    }

    @Test
    fun expenseWithoutMembers_isThePayersOwn() = runBlocking {
        version1 {
            trip("Goa", "11,12")
            expense(tripId = 1, amount = 40f, paidBy = "12", members = "")
        }

        val dao = migrate().tripDao()

        val ben = dao.getTrip(1)!!.members.single { it.contactId == "12" }.id
        assertEquals(mapOf(ben to 40_00L), dao.getExpenses(1).single().parts())
    }

    @Test
    fun payerMissingFromTheTripsMembers_becomesTheNextMember() = runBlocking {
        version1 {
            trip("Goa", "11,12")
            expense(tripId = 1, amount = 10f, paidBy = "15", members = "11,12")
        }

        val dao = migrate().tripDao()

        val members = dao.getTrip(1)!!.members.sortedBy { it.id }
        assertEquals(
            listOf("Member 1" to "11", "Member 2" to "12", "Member 3" to "15"),
            members.map { it.name to it.contactId }
        )
        assertEquals(members[2].id, dao.getExpenses(1).single().expense.paidBy)
    }

    @Test
    fun oldTablesAreRemovedAndNewIdsContinue() = runBlocking {
        version1 {
            trip("Goa", "11")
            trip("Ooty", "11")
        }

        val dao = migrate().tripDao()

        val tables = names("SELECT name FROM sqlite_master WHERE type = 'table'")
        assertTrue(tables.containsAll(listOf("trip", "member", "expense", "expense_split")))
        assertTrue(
            tables.none {
                it in
                    listOf(TRIPS_MASTER_TABLE, TRIP_EXPENSE_TABLE, EXPENSE_SHARE_TABLE)
            }
        )
        assertEquals(3L, dao.addTrip(TripEntity(name = "Kochi", startDate = 0), emptyList()))
    }

    @Test
    fun emptyDatabaseIsMigrated() = runBlocking {
        version1 { }

        assertEquals(emptyList<TripWithMembers>(), migrate().tripDao().getTrips())
    }

    // Version 1 fixture

    private class Version1Builder(val db: SQLiteDatabase) {
        fun trip(name: String, memberIds: String, startDate: Long = 0, settled: Boolean = false) {
            db.insertOrThrow(
                TRIPS_MASTER_TABLE,
                null,
                ContentValues().apply {
                    put(TRIPS_MASTER_TRIP_NAME, name)
                    put(TRIPS_MASTER_MEMBER_IDS, memberIds)
                    put(TRIPS_MASTER_TRIP_START_DATE, startDate)
                    put(TRIPS_MASTER_TRIP_TOTAL_EXPENSES, 0f)
                    put(TRIPS_MASTER_EXPENSES_SETTLED, settled)
                }
            )
        }

        fun expense(
            tripId: Long,
            amount: Float,
            paidBy: String,
            members: String,
            category: String = "",
            note: String = ""
        ) {
            db.insertOrThrow(
                TRIP_EXPENSE_TABLE,
                null,
                ContentValues().apply {
                    put(TRIP_EXPENSE_TRIP_ID, tripId.toString())
                    put(TRIP_EXPENSE_AMOUNT, amount)
                    put(TRIP_EXPENSE_PAID_BY, paidBy)
                    put(TRIP_EXPENSE_MEMBERS, members)
                    put(TRIP_EXPENSE_CATEGORY, category)
                    put(TRIP_EXPENSE_NOTE, note)
                }
            )
        }

        fun share(tripId: Long, memberId: String, share: Float) {
            db.insertOrThrow(
                EXPENSE_SHARE_TABLE,
                null,
                ContentValues().apply {
                    put(EXPENSE_SHARE_TRIP_ID, tripId.toString())
                    put(EXPENSE_SHARE_MEMBER_ID, memberId)
                    put(EXPENSE_SHARE_MEMBER_SHARE, share)
                }
            )
        }
    }

    private fun version1(content: Version1Builder.() -> Unit) {
        val db = context.openOrCreateDatabase(TripMeterDatabase.NAME, Context.MODE_PRIVATE, null)
        db.execSQL(Version1Schema.TRIPS_MASTER_SQL)
        db.execSQL(Version1Schema.TRIP_EXPENSE_SQL)
        db.execSQL(Version1Schema.EXPENSE_SHARE_SQL)
        db.version = 1
        Version1Builder(db).content()
        db.close()
    }

    private fun migrate() =
        Room.databaseBuilder(context, TripMeterDatabase::class.java, TripMeterDatabase.NAME)
            .addMigrations(Migration1To2())
            .build()
            .also { database = it }

    private fun names(sql: String): List<String> =
        database!!.openHelper.readableDatabase.query(sql).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    private fun count(table: String): Int =
        database!!.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use {
            it.moveToFirst()
            it.getInt(0)
        }

    private fun ExpenseWithSplits.parts() = splits.sortedBy { it.memberId }.associate {
        it.memberId to
            it.amount
    }
}
