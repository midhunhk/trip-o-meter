package com.ae.apps.tripmeter.database

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ae.apps.tripmeter.database.Version1Schema.EXPENSE_SHARE_TABLE
import com.ae.apps.tripmeter.database.Version1Schema.MEMBER_ID_SEPARATOR
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_EXPENSES_SETTLED
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_ID
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_MEMBER_IDS
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_TABLE
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_TRIP_NAME
import com.ae.apps.tripmeter.database.Version1Schema.TRIPS_MASTER_TRIP_START_DATE
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_AMOUNT
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_CATEGORY
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_ID
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_MEMBERS
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_NOTE
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_PAID_BY
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_TABLE
import com.ae.apps.tripmeter.database.Version1Schema.TRIP_EXPENSE_TRIP_ID
import com.ae.apps.tripmeter.domain.Money
import com.ae.apps.tripmeter.domain.SplitCalculator

/** Looks up contact names by contact id; contacts it cannot read are left out. */
fun interface ContactNames {
    fun namesOf(contactIds: Collection<String>): Map<String, String>
}

/**
 * Converts the version 1 database (Trip O Meter 2.0 to 3.x) to the first Room schema.
 *
 * - Trips and expenses keep their ids.
 * - Each contact id in a trip becomes a member of that trip, named from the phone's contacts
 *   when [contactNames] can read them, else "Member 1", "Member 2"… ([fallbackName]).
 * - Amounts become minor units, rounding half up.
 * - Each expense is split again from its own members, so expenses that versions before 4.0
 *   split wrongly (bug B2) come out right. The stored shares are not carried over.
 * - Expenses whose trip no longer exists (left behind by bug B1) are dropped.
 */
class Migration1To2(
    private val contactNames: ContactNames,
    private val fallbackName: (position: Int) -> String = { "Member $it" }
) : Migration(1, 2) {

    override fun migrate(db: SupportSQLiteDatabase) {
        val trips = db.query(
            "SELECT $TRIPS_MASTER_ID, $TRIPS_MASTER_TRIP_NAME, $TRIPS_MASTER_MEMBER_IDS, " +
                "$TRIPS_MASTER_TRIP_START_DATE, $TRIPS_MASTER_EXPENSES_SETTLED " +
                "FROM $TRIPS_MASTER_TABLE ORDER BY $TRIPS_MASTER_ID"
        ).use { cursor -> cursor.rows { readTrip() } }
        val expenses = db.query(
            "SELECT $TRIP_EXPENSE_ID, $TRIP_EXPENSE_TRIP_ID, $TRIP_EXPENSE_AMOUNT, " +
                "$TRIP_EXPENSE_PAID_BY, $TRIP_EXPENSE_MEMBERS, $TRIP_EXPENSE_CATEGORY, " +
                "$TRIP_EXPENSE_NOTE FROM $TRIP_EXPENSE_TABLE ORDER BY $TRIP_EXPENSE_ID"
        ).use { cursor -> cursor.rows { readExpense() } }

        val contactIds = trips.flatMap { it.contactIds } +
            expenses.flatMap { it.contactIds + listOfNotNull(it.payerContactId) }
        val names = try {
            contactNames.namesOf(contactIds.toSet())
        } catch (e: RuntimeException) {
            // For example a SecurityException when contacts can no longer be read
            emptyMap()
        }

        createTables(db)

        // Member id for each (trip id, contact id)
        val members = HashMap<Pair<Long, String>, Long>()
        val memberCount = HashMap<Long, Int>()
        fun memberOf(tripId: Long, contactId: String): Long =
            members.getOrPut(tripId to contactId) {
                val position = (memberCount[tripId] ?: 0) + 1
                memberCount[tripId] = position
                db.insert(
                    "member",
                    CONFLICT_ABORT,
                    ContentValues().apply {
                        put("trip_id", tripId)
                        put("name", names[contactId] ?: fallbackName(position))
                        put("contact_id", contactId)
                    }
                )
            }

        for (trip in trips) {
            db.insert(
                "trip",
                CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", trip.id)
                    put("name", trip.name)
                    put("start_date", trip.startDate)
                    put("settled", trip.settled)
                }
            )
            trip.contactIds.forEach { memberOf(trip.id, it) }
        }

        val tripIds = trips.map { it.id }.toSet()
        for (expense in expenses) {
            val tripId = expense.tripId ?: continue
            if (tripId !in tripIds || expense.amount <= 0) continue
            val payerContactId =
                expense.payerContactId ?: expense.contactIds.firstOrNull() ?: continue

            val payer = memberOf(tripId, payerContactId)
            val parts = SplitCalculator.parts(
                expense.amount,
                expense.contactIds.map {
                    memberOf(tripId, it)
                }
            )
                // An expense without members was the payer's own
                .ifEmpty { mapOf(payer to expense.amount) }

            db.insert(
                "expense",
                CONFLICT_ABORT,
                ContentValues().apply {
                    put("id", expense.id)
                    put("trip_id", tripId)
                    put("amount", expense.amount)
                    put("paid_by", payer)
                    put("category", expense.category)
                    put("note", expense.note)
                }
            )
            for ((memberId, amount) in parts) {
                db.insert(
                    "expense_split",
                    CONFLICT_ABORT,
                    ContentValues().apply {
                        put("expense_id", expense.id)
                        put("member_id", memberId)
                        put("amount", amount)
                    }
                )
            }
        }

        db.execSQL("DROP TABLE $EXPENSE_SHARE_TABLE")
        db.execSQL("DROP TABLE $TRIP_EXPENSE_TABLE")
        db.execSQL("DROP TABLE $TRIPS_MASTER_TABLE")
    }

    /** The version 2 tables, exactly as Room creates them (see schemas/…/2.json). */
    private fun createTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `trip` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `start_date` INTEGER NOT NULL, " +
                "`settled` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `member` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`trip_id` INTEGER NOT NULL, `name` TEXT NOT NULL, `contact_id` TEXT, " +
                "FOREIGN KEY(`trip_id`) REFERENCES `trip`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_member_trip_id` ON `member` (`trip_id`)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `expense` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`trip_id` INTEGER NOT NULL, `amount` INTEGER NOT NULL, " +
                "`paid_by` INTEGER NOT NULL, " +
                "`category` TEXT NOT NULL, `note` TEXT NOT NULL, " +
                "FOREIGN KEY(`trip_id`) REFERENCES `trip`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`paid_by`) REFERENCES `member`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expense_trip_id` ON `expense` (`trip_id`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expense_paid_by` ON `expense` (`paid_by`)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `expense_split` (" +
                "`expense_id` INTEGER NOT NULL, " +
                "`member_id` INTEGER NOT NULL, `amount` INTEGER NOT NULL, " +
                "PRIMARY KEY(`expense_id`, `member_id`), " +
                "FOREIGN KEY(`expense_id`) REFERENCES `expense`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`member_id`) REFERENCES `member`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expense_split_member_id` " +
                "ON `expense_split` (`member_id`)"
        )
    }

    private class OldTrip(
        val id: Long,
        val name: String,
        val contactIds: List<String>,
        val startDate: Long,
        val settled: Boolean
    )

    private class OldExpense(
        val id: Long,
        val tripId: Long?,
        val amount: Long,
        val payerContactId: String?,
        val contactIds: List<String>,
        val category: String,
        val note: String
    )

    private fun Cursor.readTrip() = OldTrip(
        id = getLong(0),
        name = getString(1).orEmpty(),
        contactIds = splitIds(getString(2)),
        startDate = if (isNull(3)) 0 else getLong(3),
        settled = !isNull(4) && getInt(4) != 0
    )

    private fun Cursor.readExpense() = OldExpense(
        id = getLong(0),
        tripId = getString(1)?.trim()?.toLongOrNull(),
        amount = if (isNull(2)) 0 else Money.toMinor(getDouble(2)),
        payerContactId = getString(3)?.trim()?.ifEmpty { null },
        contactIds = splitIds(getString(4)),
        category = getString(5).orEmpty(),
        note = getString(6).orEmpty()
    )

    private fun splitIds(ids: String?): List<String> =
        ids.orEmpty().split(MEMBER_ID_SEPARATOR).map {
            it.trim()
        }.filter { it.isNotEmpty() }.distinct()

    private inline fun <T> Cursor.rows(read: Cursor.() -> T): List<T> {
        val rows = ArrayList<T>(count)
        while (moveToNext()) rows += read()
        return rows
    }
}
