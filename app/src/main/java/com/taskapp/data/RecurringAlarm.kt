package com.taskapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "recurring_alarms")
data class RecurringAlarm(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val time: String, // Format: "HH:mm" (e.g., "07:30")
    val recurrenceType: RecurrenceType,
    val daysOfWeek: String = "", // Comma-separated days for weekly: "MON,WED,FRI"
    val isEnabled: Boolean = true,
    val createdAt: Date = Date()
)

enum class RecurrenceType {
    DAILY,
    WEEKLY,
    WEEKDAYS, // Monday to Friday
    WEEKENDS  // Saturday and Sunday
}

enum class DayOfWeek(val displayName: String, val value: String) {
    MONDAY("Monday", "MON"),
    TUESDAY("Tuesday", "TUE"),
    WEDNESDAY("Wednesday", "WED"),
    THURSDAY("Thursday", "THU"),
    FRIDAY("Friday", "FRI"),
    SATURDAY("Saturday", "SAT"),
    SUNDAY("Sunday", "SUN")
}