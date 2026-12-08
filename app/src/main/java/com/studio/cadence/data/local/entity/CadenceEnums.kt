package com.studio.cadence.data.local.entity

enum class ProjectViewMode {
    LIST,
    BOARD,
    CALENDAR,
}

enum class TaskPriority(val flagCode: String, val label: String, val sortRank: Int) {
    HIGH(flagCode = "P1", label = "Critical", sortRank = 1),
    MEDIUM(flagCode = "P2", label = "High", sortRank = 2),
    LOW(flagCode = "P3", label = "Medium", sortRank = 3),
    NONE(flagCode = "P4", label = "None", sortRank = 4);

    fun defaultUrgent(): Boolean = this == HIGH || this == LOW
    fun defaultImportant(): Boolean = this == HIGH || this == MEDIUM
}

enum class GeofenceTrigger {
    ARRIVE,
    DEPART,
    NONE,
}

enum class TaskCommentEventType {
    COMMENT,
    STATUS_CHANGE,
    RESCHEDULED,
}

enum class FocusSessionType {
    POMODORO,
    SHORT_BREAK,
    LONG_BREAK,
    STOPWATCH,
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class TaskGroupOption(val label: String) {
    NONE("None"),
    SECTION("Section"),
    PRIORITY("Priority"),
    DATE("Date"),
    TAG("Tag"),
    PLACE("Place"),
    PROJECT("Project"),
}

enum class TaskSortOption(val label: String) {
    MANUAL("Manual Order"),
    DUE_DATE("Due Date"),
    PRIORITY("Priority"),
    ESTIMATED_POMODOROS("Estimated Pomodoros"),
    CREATED_AT("Created"),
    TITLE("Title"),
}

enum class TaskSmartFilter(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    INBOX("Inbox"),
    UNDATED("Undated"),
    ALL("All"),
    PROJECT("Project"),
}

enum class TaskBucket {
    TODAY,
    INBOX,
    UPCOMING,
    BACKLOG,
}

enum class CalendarViewMode {
    DAY,
    MULTI_DAY,
    MONTH,
}

enum class AmbientSoundscape(val label: String) {
    NONE("Silence"),
    BROWN_NOISE("Brown Noise"),
    PINK_NOISE("Pink Noise"),
    WHITE_NOISE("White Noise"),
    RAIN("Rain"),
    OCEAN_WAVES("Ocean Waves"),
    FOREST_WIND("Forest Wind"),
    FIREPLACE("Fireplace"),
    METRONOME("Metronome"),
}
