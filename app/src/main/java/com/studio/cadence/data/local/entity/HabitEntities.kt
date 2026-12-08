package com.studio.cadence.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val emoji: String = "",
    val colorHex: String = "#2B3A67",
    val category: String = "General",
    val targetValue: Float = 1f,
    val unitLabel: String = "",
    val frequencyDaysMask: Int = ALL_DAYS_MASK,
    val reminderTimeMinutes: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val MONDAY_BIT = 1 shl 0
        const val TUESDAY_BIT = 1 shl 1
        const val WEDNESDAY_BIT = 1 shl 2
        const val THURSDAY_BIT = 1 shl 3
        const val FRIDAY_BIT = 1 shl 4
        const val SATURDAY_BIT = 1 shl 5
        const val SUNDAY_BIT = 1 shl 6
        const val ALL_DAYS_MASK = 0b1111111
    }
}

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habitId", "dateEpochDay"], unique = true),
        Index(value = ["dateEpochDay"]),
    ],
)
data class HabitLogEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val dateEpochDay: Long,
    val recordedValue: Float = 0f,
    val isCompleted: Boolean = false,
)
