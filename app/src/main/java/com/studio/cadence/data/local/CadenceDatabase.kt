package com.studio.cadence.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.studio.cadence.data.local.converter.CadenceTypeConverters
import com.studio.cadence.data.local.dao.FocusDao
import com.studio.cadence.data.local.dao.HabitDao
import com.studio.cadence.data.local.dao.PlaceDao
import com.studio.cadence.data.local.dao.ProjectDao
import com.studio.cadence.data.local.dao.TaskDao
import com.studio.cadence.data.local.entity.FocusSessionEntity
import com.studio.cadence.data.local.entity.HabitEntity
import com.studio.cadence.data.local.entity.HabitLogEntity
import com.studio.cadence.data.local.entity.PlaceEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.ProjectSectionEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskCommentEntity
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskTagCrossRef

@Database(
    entities = [
        ProjectEntity::class,
        ProjectSectionEntity::class,
        TaskEntity::class,
        TagEntity::class,
        TaskTagCrossRef::class,
        PlaceEntity::class,
        TaskCommentEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        FocusSessionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(CadenceTypeConverters::class)
abstract class CadenceDatabase : RoomDatabase() {

    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun focusDao(): FocusDao
    abstract fun placeDao(): PlaceDao

    companion object {
        const val DATABASE_NAME = "cadence_local.db"

        /**
         * Seeds ONLY the default "Inbox" system project on first database creation.
         * Zero pre-populated fake tasks, habits, or analytics records.
         */
        fun createInboxSeedCallback(): Callback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                insertInboxSystemProject(db)
            }

            override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                super.onDestructiveMigration(db)
                insertInboxSystemProject(db)
            }

            private fun insertInboxSystemProject(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO projects (
                        id, name, emoji, iconName, colorHex, folderName,
                        scratchpadNote, viewMode, sortOrder, isFavorite, createdAt
                    ) VALUES (?, ?, NULL, ?, ?, NULL, '', ?, 0, 0, ?)
                    """.trimIndent(),
                    arrayOf<Any>(
                        ProjectEntity.INBOX_PROJECT_ID,
                        ProjectEntity.INBOX_PROJECT_NAME,
                        "inbox",
                        "#2B3A67",
                        ProjectViewMode.LIST.name,
                        now,
                    ),
                )
            }
        }
    }
}
