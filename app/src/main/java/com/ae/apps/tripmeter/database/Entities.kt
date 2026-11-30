package com.ae.apps.tripmeter.database

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "trip")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "start_date") val startDate: Long,
    val settled: Boolean = false
)

@Entity(
    tableName = "member",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trip_id")]
)
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "trip_id") val tripId: Long,
    val name: String,
    /** The phone contact this member was picked from, if any. */
    @ColumnInfo(name = "contact_id") val contactId: String? = null
)

/** An expense; [amount] is in minor units. A member who paid an expense cannot be deleted. */
@Entity(
    tableName = "expense",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["paid_by"]
        )
    ],
    indices = [Index("trip_id"), Index("paid_by")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "trip_id") val tripId: Long,
    val amount: Long,
    @ColumnInfo(name = "paid_by") val paidBy: Long,
    val category: String,
    val note: String
)

/** One member's part of an expense, in minor units. The parts of an expense add up to it. */
@Entity(
    tableName = "expense_split",
    primaryKeys = ["expense_id", "member_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expense_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["member_id"]
        )
    ],
    indices = [Index("member_id")]
)
data class ExpenseSplitEntity(
    @ColumnInfo(name = "expense_id") val expenseId: Long,
    @ColumnInfo(name = "member_id") val memberId: Long,
    val amount: Long
)

data class TripWithMembers(
    @Embedded val trip: TripEntity,
    @Relation(parentColumn = "id", entityColumn = "trip_id")
    val members: List<MemberEntity>
)

data class ExpenseWithSplits(
    @Embedded val expense: ExpenseEntity,
    @Relation(parentColumn = "id", entityColumn = "expense_id")
    val splits: List<ExpenseSplitEntity>
)
