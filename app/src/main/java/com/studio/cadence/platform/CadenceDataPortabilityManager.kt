package com.studio.cadence.platform

import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.TextUtils
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.room.withTransaction
import com.studio.cadence.data.local.CadenceDatabase
import com.studio.cadence.data.local.entity.FocusSessionEntity
import com.studio.cadence.data.local.entity.FocusSessionType
import com.studio.cadence.data.local.entity.GeofenceTrigger
import com.studio.cadence.data.local.entity.HabitEntity
import com.studio.cadence.data.local.entity.HabitLogEntity
import com.studio.cadence.data.local.entity.PlaceEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.ProjectSectionEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskCommentEntity
import com.studio.cadence.data.local.entity.TaskCommentEventType
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.data.local.entity.TaskTagCrossRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class BackupRestoreResult(
    val projectsCount: Int,
    val tasksCount: Int,
    val habitsCount: Int,
    val focusSessionsCount: Int,
)

@Singleton
class CadenceDataPortabilityManager @Inject constructor(
    private val database: CadenceDatabase,
) {
    private val zoneId: ZoneId = ZoneId.systemDefault()

    suspend fun exportJsonBackup(context: Context, destinationUri: Uri): BackupRestoreResult =
        withContext(Dispatchers.IO) {
            val projects = database.projectDao().observeAllProjects().first()
            val sections = database.projectDao().observeAllSections().first()
            val places = database.placeDao().observeAllPlaces().first()
            val tasks = database.taskDao().observeAllTasks().first()
            val tags = database.taskDao().observeAllTags().first()
            val crossRefs = database.taskDao().getAllTaskTagCrossRefs()
            val comments = database.taskDao().getAllComments()
            val habits = database.habitDao().observeAllHabits().first()
            val habitLogs = database.habitDao().observeAllLogs().first()
            val sessions = database.focusDao().observeAllSessions().first()

            val root = JSONObject().apply {
                put("schemaVersion", 1)
                put("exportedAt", System.currentTimeMillis())

                put(
                    "projects",
                    JSONArray().apply {
                        projects.forEach { p ->
                            put(
                                JSONObject().apply {
                                    put("id", p.id)
                                    put("name", p.name)
                                    put("emoji", p.emoji)
                                    put("iconName", p.iconName)
                                    put("colorHex", p.colorHex)
                                    put("folderName", p.folderName)
                                    put("scratchpadNote", p.scratchpadNote)
                                    put("viewMode", p.viewMode.name)
                                    put("sortOrder", p.sortOrder)
                                    put("isFavorite", p.isFavorite)
                                    put("createdAt", p.createdAt)
                                },
                            )
                        }
                    },
                )

                put(
                    "sections",
                    JSONArray().apply {
                        sections.forEach { s ->
                            put(
                                JSONObject().apply {
                                    put("id", s.id)
                                    put("projectId", s.projectId)
                                    put("name", s.name)
                                    put("sortOrder", s.sortOrder)
                                },
                            )
                        }
                    },
                )

                put(
                    "places",
                    JSONArray().apply {
                        places.forEach { pl ->
                            put(
                                JSONObject().apply {
                                    put("id", pl.id)
                                    put("name", pl.name)
                                    put("latitude", pl.latitude)
                                    put("longitude", pl.longitude)
                                    put("radiusMeters", pl.radiusMeters.toDouble())
                                    put("iconName", pl.iconName)
                                },
                            )
                        }
                    },
                )

                put(
                    "tasks",
                    JSONArray().apply {
                        tasks.forEach { t ->
                            put(
                                JSONObject().apply {
                                    put("id", t.id)
                                    put("projectId", t.projectId)
                                    put("sectionId", t.sectionId)
                                    put("parentTaskId", t.parentTaskId)
                                    put("title", t.title)
                                    put("description", t.description)
                                    put("emoji", t.emoji)
                                    put("priority", t.priority.name)
                                    put("isUrgent", t.isUrgent)
                                    put("isImportant", t.isImportant)
                                    put("startDateEpochMillis", t.startDateEpochMillis)
                                    put("dueDateEpochMillis", t.dueDateEpochMillis)
                                    put("dueTimeMinutes", t.dueTimeMinutes)
                                    put("durationMinutes", t.durationMinutes)
                                    put("isDateIndependent", t.isDateIndependent)
                                    put("recurrenceRule", t.recurrenceRule)
                                    put("repeatFromCompletion", t.repeatFromCompletion)
                                    put("estimatedPomodoros", t.estimatedPomodoros)
                                    put("completedPomodoros", t.completedPomodoros)
                                    put("geofencePlaceId", t.geofencePlaceId)
                                    put("geofenceTrigger", t.geofenceTrigger.name)
                                    put("isCompleted", t.isCompleted)
                                    put("completedAt", t.completedAt)
                                    put("sortOrder", t.sortOrder)
                                    put("createdAt", t.createdAt)
                                    put("updatedAt", t.updatedAt)
                                },
                            )
                        }
                    },
                )

                put(
                    "tags",
                    JSONArray().apply {
                        tags.forEach { tag ->
                            put(
                                JSONObject().apply {
                                    put("id", tag.id)
                                    put("name", tag.name)
                                    put("colorHex", tag.colorHex)
                                },
                            )
                        }
                    },
                )

                put(
                    "taskTagCrossRefs",
                    JSONArray().apply {
                        crossRefs.forEach { ref ->
                            put(
                                JSONObject().apply {
                                    put("taskId", ref.taskId)
                                    put("tagId", ref.tagId)
                                },
                            )
                        }
                    },
                )

                put(
                    "comments",
                    JSONArray().apply {
                        comments.forEach { c ->
                            put(
                                JSONObject().apply {
                                    put("id", c.id)
                                    put("taskId", c.taskId)
                                    put("body", c.body)
                                    put("eventType", c.eventType.name)
                                    put("createdAt", c.createdAt)
                                },
                            )
                        }
                    },
                )

                put(
                    "habits",
                    JSONArray().apply {
                        habits.forEach { h ->
                            put(
                                JSONObject().apply {
                                    put("id", h.id)
                                    put("title", h.title)
                                    put("emoji", h.emoji)
                                    put("colorHex", h.colorHex)
                                    put("category", h.category)
                                    put("targetValue", h.targetValue.toDouble())
                                    put("unitLabel", h.unitLabel)
                                    put("frequencyDaysMask", h.frequencyDaysMask)
                                    put("reminderTimeMinutes", h.reminderTimeMinutes)
                                    put("createdAt", h.createdAt)
                                },
                            )
                        }
                    },
                )

                put(
                    "habitLogs",
                    JSONArray().apply {
                        habitLogs.forEach { l ->
                            put(
                                JSONObject().apply {
                                    put("id", l.id)
                                    put("habitId", l.habitId)
                                    put("dateEpochDay", l.dateEpochDay)
                                    put("recordedValue", l.recordedValue.toDouble())
                                    put("isCompleted", l.isCompleted)
                                },
                            )
                        }
                    },
                )

                put(
                    "focusSessions",
                    JSONArray().apply {
                        sessions.forEach { fs ->
                            put(
                                JSONObject().apply {
                                    put("id", fs.id)
                                    put("taskId", fs.taskId)
                                    put("projectId", fs.projectId)
                                    put("startEpochMillis", fs.startEpochMillis)
                                    put("endEpochMillis", fs.endEpochMillis)
                                    put("durationSeconds", fs.durationSeconds)
                                    put("sessionType", fs.sessionType.name)
                                    put("wasCompleted", fs.wasCompleted)
                                    put("ambientSound", fs.ambientSound)
                                },
                            )
                        }
                    },
                )
            }

            context.contentResolver.openOutputStream(destinationUri)?.bufferedWriter()?.use { writer ->
                writer.write(root.toString(2))
            } ?: error("Unable to open destination file for writing.")

            BackupRestoreResult(
                projectsCount = projects.size,
                tasksCount = tasks.size,
                habitsCount = habits.size,
                focusSessionsCount = sessions.size,
            )
        }

    suspend fun importJsonBackup(context: Context, sourceUri: Uri): BackupRestoreResult =
        withContext(Dispatchers.IO) {
            val rawJson = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }
                ?: error("Unable to read backup file.")
            val root = JSONObject(rawJson)

            val projectsArr = root.optJSONArray("projects") ?: JSONArray()
            val sectionsArr = root.optJSONArray("sections") ?: JSONArray()
            val placesArr = root.optJSONArray("places") ?: JSONArray()
            val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
            val tagsArr = root.optJSONArray("tags") ?: JSONArray()
            val refsArr = root.optJSONArray("taskTagCrossRefs") ?: JSONArray()
            val commentsArr = root.optJSONArray("comments") ?: JSONArray()
            val habitsArr = root.optJSONArray("habits") ?: JSONArray()
            val logsArr = root.optJSONArray("habitLogs") ?: JSONArray()
            val sessionsArr = root.optJSONArray("focusSessions") ?: JSONArray()

            val projects = (0 until projectsArr.length()).map { i ->
                val o = projectsArr.getJSONObject(i)
                ProjectEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    emoji = o.optStringOrNull("emoji"),
                    iconName = o.optString("iconName", "folder"),
                    colorHex = o.optString("colorHex", "#2B3A67"),
                    folderName = o.optStringOrNull("folderName"),
                    scratchpadNote = o.optString("scratchpadNote", ""),
                    viewMode = ProjectViewMode.entries.firstOrNull { it.name == o.optString("viewMode") }
                        ?: ProjectViewMode.LIST,
                    sortOrder = o.optInt("sortOrder", 0),
                    isFavorite = o.optBoolean("isFavorite", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                )
            }

            val sections = (0 until sectionsArr.length()).map { i ->
                val o = sectionsArr.getJSONObject(i)
                ProjectSectionEntity(
                    id = o.getString("id"),
                    projectId = o.getString("projectId"),
                    name = o.getString("name"),
                    sortOrder = o.optInt("sortOrder", 0),
                )
            }

            val places = (0 until placesArr.length()).map { i ->
                val o = placesArr.getJSONObject(i)
                PlaceEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    latitude = o.optDouble("latitude", 0.0),
                    longitude = o.optDouble("longitude", 0.0),
                    radiusMeters = o.optDouble("radiusMeters", 150.0).toFloat(),
                    iconName = o.optString("iconName", "place"),
                )
            }

            val tasks = (0 until tasksArr.length()).map { i ->
                val o = tasksArr.getJSONObject(i)
                TaskEntity(
                    id = o.getString("id"),
                    projectId = o.optStringOrNull("projectId"),
                    sectionId = o.optStringOrNull("sectionId"),
                    parentTaskId = o.optStringOrNull("parentTaskId"),
                    title = o.getString("title"),
                    description = o.optString("description", ""),
                    emoji = o.optStringOrNull("emoji"),
                    priority = TaskPriority.entries.firstOrNull { it.name == o.optString("priority") }
                        ?: TaskPriority.NONE,
                    isUrgent = o.optBoolean("isUrgent", false),
                    isImportant = o.optBoolean("isImportant", false),
                    startDateEpochMillis = o.optLongOrNull("startDateEpochMillis"),
                    dueDateEpochMillis = o.optLongOrNull("dueDateEpochMillis"),
                    dueTimeMinutes = o.optIntOrNull("dueTimeMinutes"),
                    durationMinutes = o.optInt("durationMinutes", 30),
                    isDateIndependent = o.optBoolean("isDateIndependent", false),
                    recurrenceRule = o.optStringOrNull("recurrenceRule"),
                    repeatFromCompletion = o.optBoolean("repeatFromCompletion", false),
                    estimatedPomodoros = o.optInt("estimatedPomodoros", 1),
                    completedPomodoros = o.optInt("completedPomodoros", 0),
                    geofencePlaceId = o.optStringOrNull("geofencePlaceId"),
                    geofenceTrigger = GeofenceTrigger.entries.firstOrNull { it.name == o.optString("geofenceTrigger") }
                        ?: GeofenceTrigger.NONE,
                    isCompleted = o.optBoolean("isCompleted", false),
                    completedAt = o.optLongOrNull("completedAt"),
                    sortOrder = o.optInt("sortOrder", 0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                )
            }

            val tags = (0 until tagsArr.length()).map { i ->
                val o = tagsArr.getJSONObject(i)
                TagEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    colorHex = o.optString("colorHex", "#3A4F7A"),
                )
            }

            val refs = (0 until refsArr.length()).map { i ->
                val o = refsArr.getJSONObject(i)
                TaskTagCrossRef(taskId = o.getString("taskId"), tagId = o.getString("tagId"))
            }

            val comments = (0 until commentsArr.length()).map { i ->
                val o = commentsArr.getJSONObject(i)
                TaskCommentEntity(
                    id = o.getString("id"),
                    taskId = o.getString("taskId"),
                    body = o.getString("body"),
                    eventType = TaskCommentEventType.entries.firstOrNull { it.name == o.optString("eventType") }
                        ?: TaskCommentEventType.COMMENT,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                )
            }

            val habits = (0 until habitsArr.length()).map { i ->
                val o = habitsArr.getJSONObject(i)
                HabitEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    emoji = o.optString("emoji", ""),
                    colorHex = o.optString("colorHex", "#2B3A67"),
                    category = o.optString("category", "General"),
                    targetValue = o.optDouble("targetValue", 1.0).toFloat(),
                    unitLabel = o.optString("unitLabel", ""),
                    frequencyDaysMask = o.optInt("frequencyDaysMask", HabitEntity.ALL_DAYS_MASK),
                    reminderTimeMinutes = o.optIntOrNull("reminderTimeMinutes"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                )
            }

            val logs = (0 until logsArr.length()).map { i ->
                val o = logsArr.getJSONObject(i)
                HabitLogEntity(
                    id = o.getString("id"),
                    habitId = o.getString("habitId"),
                    dateEpochDay = o.getLong("dateEpochDay"),
                    recordedValue = o.optDouble("recordedValue", 0.0).toFloat(),
                    isCompleted = o.optBoolean("isCompleted", false),
                )
            }

            val sessions = (0 until sessionsArr.length()).map { i ->
                val o = sessionsArr.getJSONObject(i)
                FocusSessionEntity(
                    id = o.getString("id"),
                    taskId = o.optStringOrNull("taskId"),
                    projectId = o.optStringOrNull("projectId"),
                    startEpochMillis = o.getLong("startEpochMillis"),
                    endEpochMillis = o.getLong("endEpochMillis"),
                    durationSeconds = o.getInt("durationSeconds"),
                    sessionType = FocusSessionType.entries.firstOrNull { it.name == o.optString("sessionType") }
                        ?: FocusSessionType.POMODORO,
                    wasCompleted = o.optBoolean("wasCompleted", true),
                    ambientSound = o.optStringOrNull("ambientSound"),
                )
            }

            database.withTransaction {
                // Insert parent entities before foreign-key dependents
                projects.forEach { database.projectDao().upsertProject(it) }
                sections.forEach { database.projectDao().upsertSection(it) }
                places.forEach { database.placeDao().upsertPlace(it) }
                // Insert root tasks first, then child tasks to respect self-referencing FK
                val roots = tasks.filter { it.parentTaskId == null }
                val children = tasks.filter { it.parentTaskId != null }
                roots.forEach { database.taskDao().upsertTask(it) }
                children.forEach { database.taskDao().upsertTask(it) }
                tags.forEach { database.taskDao().insertTag(it) }
                refs.forEach { database.taskDao().insertTaskTagCrossRef(it) }
                comments.forEach { database.taskDao().insertComment(it) }
                habits.forEach { database.habitDao().upsertHabit(it) }
                logs.forEach { database.habitDao().upsertHabitLog(it) }
                sessions.forEach { database.focusDao().insertSession(it) }
            }

            BackupRestoreResult(
                projectsCount = projects.size,
                tasksCount = tasks.size,
                habitsCount = habits.size,
                focusSessionsCount = sessions.size,
            )
        }

    suspend fun exportTasksCsv(context: Context, destinationUri: Uri): Int =
        withContext(Dispatchers.IO) {
            val tasksWithTags = database.taskDao().observeAllTasksWithTags().first()
            val projectsById = database.projectDao().observeAllProjects().first().associateBy { it.id }

            val csv = buildString {
                appendLine("Title,Project,Priority,Urgent,Important,DueDate,DueTime,DurationMin,PomodorosCompleted,PomodorosEstimated,Tags,Completed")
                tasksWithTags.forEach { item ->
                    val t = item.task
                    val projName = t.projectId?.let { projectsById[it]?.name } ?: ProjectEntity.INBOX_PROJECT_NAME
                    val dueStr = t.dueDateEpochMillis?.let {
                        Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate().toString()
                    }.orEmpty()
                    val timeStr = t.dueTimeMinutes?.let {
                        String.format(Locale.US, "%02d:%02d", it / 60, it % 60)
                    }.orEmpty()
                    val tagStr = item.tags.joinToString(";") { it.name }
                    appendLine(
                        listOf(
                            t.title,
                            projName,
                            t.priority.flagCode,
                            t.isUrgent.toString(),
                            t.isImportant.toString(),
                            dueStr,
                            timeStr,
                            t.durationMinutes.toString(),
                            t.completedPomodoros.toString(),
                            t.estimatedPomodoros.toString(),
                            tagStr,
                            t.isCompleted.toString(),
                        ).joinToString(",") { escapeCsv(it) },
                    )
                }
            }

            context.contentResolver.openOutputStream(destinationUri)?.bufferedWriter()?.use { writer ->
                writer.write(csv)
            } ?: error("Unable to open CSV destination.")

            tasksWithTags.size
        }

    suspend fun printTaskChecklist(context: Context) {
        val tasksWithTags = withContext(Dispatchers.IO) {
            database.taskDao().observeAllTasksWithTags().first()
        }
        val projectsById = withContext(Dispatchers.IO) {
            database.projectDao().observeAllProjects().first().associateBy { it.id }
        }

        val todayStr = LocalDate.now(zoneId).format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US))
        val pending = tasksWithTags.filter { !it.task.isCompleted && it.task.parentTaskId == null }
        val completed = tasksWithTags.filter { it.task.isCompleted && it.task.parentTaskId == null }

        val html = buildString {
            append(
                """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta charset="utf-8"/>
                  <style>
                    body { font-family: sans-serif; color: #111; background: #fff; margin: 24px; line-height: 1.45; }
                    h1 { font-size: 20pt; margin: 0 0 4px 0; letter-spacing: -0.5px; }
                    .subtitle { font-size: 10pt; color: #555; margin-bottom: 18px; border-bottom: 1.5px solid #111; padding-bottom: 8px; }
                    h2 { font-size: 12pt; margin: 16px 0 8px 0; text-transform: uppercase; letter-spacing: 0.8px; }
                    ul { list-style: none; padding: 0; margin: 0; }
                    li { display: flex; align-items: flex-start; padding: 6px 0; border-bottom: 0.5px solid #ddd; font-size: 11pt; }
                    .box { display: inline-block; width: 13px; height: 13px; border: 1.4px solid #111; margin-right: 10px; margin-top: 3px; flex-shrink: 0; text-align: center; font-size: 9pt; line-height: 13px; }
                    .meta { font-size: 9pt; color: #555; margin-left: 6px; font-variant-numeric: tabular-nums; }
                    .done { text-decoration: line-through; color: #666; }
                  </style>
                </head>
                <body>
                  <h1>Cadence Checklist</h1>
                  <div class="subtitle">${TextUtils.htmlEncode(todayStr)} &middot; ${pending.size} open &middot; ${completed.size} completed</div>
                """.trimIndent(),
            )

            append("<h2>Open Tasks</h2><ul>")
            if (pending.isEmpty()) {
                append("<li>No open tasks.</li>")
            } else {
                pending.forEach { item ->
                    val t = item.task
                    val proj = t.projectId?.let { projectsById[it]?.name } ?: "Inbox"
                    val due = t.dueDateEpochMillis?.let {
                        Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
                            .format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
                    }
                    val metaParts = buildList {
                        add(t.priority.flagCode)
                        add(proj)
                        if (due != null) add(due)
                        add("${t.durationMinutes}m")
                    }.joinToString(" | ")

                    append(
                        """<li><span class="box"></span><div><span>${TextUtils.htmlEncode(t.title)}</span><span class="meta">${TextUtils.htmlEncode(metaParts)}</span></div></li>""",
                    )
                }
            }
            append("</ul>")

            if (completed.isNotEmpty()) {
                append("<h2>Completed</h2><ul>")
                completed.take(25).forEach { item ->
                    append(
                        """<li><span class="box">&#10003;</span><span class="done">${TextUtils.htmlEncode(item.task.title)}</span></li>""",
                    )
                }
                append("</ul>")
            }

            append("</body></html>")
        }

        withContext(Dispatchers.Main) {
            val webView = WebView(context)
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true

                override fun onPageFinished(view: WebView, url: String?) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                    val jobName = "Cadence_Checklist_${LocalDate.now(zoneId)}"
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    printManager.print(
                        jobName,
                        adapter,
                        PrintAttributes.Builder()
                            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                            .build(),
                    )
                }
            }
            webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (isNull(key) || !has(key)) null else optLong(key)

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (isNull(key) || !has(key)) null else optInt(key)
}
