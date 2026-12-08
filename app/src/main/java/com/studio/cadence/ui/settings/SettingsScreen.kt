package com.studio.cadence.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.AppThemeMode
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val biometricSupported = remember(context) {
        val status = BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        )
        status == BiometricManager.BIOMETRIC_SUCCESS || status == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED
    }

    val jsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportJsonBackup(context, uri)
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importJsonBackup(context, uri)
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportCsvTasks(context, uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.updateDailyReminder(context, true, prefs.dailyReminderMinutes)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Settings", style = MaterialTheme.typography.headlineSmall) },
            navigationIcon = {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        if (isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (statusMessage != null) {
                item(key = "status_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            // Security & Biometric App Lock
            item(key = "security_section") {
                SettingsCard(title = "Security") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric App Lock", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (biometricSupported) {
                                    "Require fingerprint, face, or device PIN on launch"
                                } else {
                                    "Biometric authentication not available on this device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.biometricAppLockEnabled,
                            enabled = biometricSupported,
                            onCheckedChange = viewModel::setBiometricLockEnabled,
                            modifier = Modifier.testTag("settings_biometric_switch"),
                        )
                    }
                }
            }

            // Pomodoro & Focus Preferences
            item(key = "pomodoro_section") {
                SettingsCard(title = "Pomodoro & Daily Goal") {
                    DurationStepperRow(
                        label = "Focus Duration",
                        valueMinutes = prefs.pomodoroFocusMinutes,
                        step = 5,
                        min = 5,
                        max = 120,
                        onChange = { next ->
                            viewModel.updatePomodoroDurations(next, prefs.shortBreakMinutes, prefs.longBreakMinutes)
                        },
                    )
                    DurationStepperRow(
                        label = "Short Break",
                        valueMinutes = prefs.shortBreakMinutes,
                        step = 1,
                        min = 1,
                        max = 30,
                        onChange = { next ->
                            viewModel.updatePomodoroDurations(prefs.pomodoroFocusMinutes, next, prefs.longBreakMinutes)
                        },
                    )
                    DurationStepperRow(
                        label = "Long Break",
                        valueMinutes = prefs.longBreakMinutes,
                        step = 5,
                        min = 5,
                        max = 60,
                        onChange = { next ->
                            viewModel.updatePomodoroDurations(prefs.pomodoroFocusMinutes, prefs.shortBreakMinutes, next)
                        },
                    )
                    DurationStepperRow(
                        label = "Daily Focus Goal",
                        valueMinutes = prefs.dailyFocusGoalMinutes,
                        step = 15,
                        min = 15,
                        max = 600,
                        onChange = viewModel::setDailyFocusGoal,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Completion Sound Alert", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Play an audible chime when a focus or break block completes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.pomodoroSoundAlertEnabled,
                            onCheckedChange = viewModel::setSoundAlertEnabled,
                        )
                    }
                }
            }

            // Notifications & Exact Alarm Reminders
            item(key = "notifications_section") {
                SettingsCard(title = "Notifications & Exact Alarms") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Planning Reminder", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Scheduled with Android AlarmManager exact reminders",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.dailyReminderEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        return@Switch
                                    }
                                }
                                viewModel.updateDailyReminder(context, enable, prefs.dailyReminderMinutes)
                            },
                            modifier = Modifier.testTag("settings_reminder_switch"),
                        )
                    }

                    if (prefs.dailyReminderEnabled) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                8 * 60 to "08:00",
                                9 * 60 to "09:00",
                                12 * 60 to "12:00",
                                18 * 60 to "18:00",
                                20 * 60 to "20:00",
                            ).forEach { (mins, label) ->
                                FilterChip(
                                    selected = prefs.dailyReminderMinutes == mins,
                                    onClick = { viewModel.updateDailyReminder(context, true, mins) },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium.tabular()) },
                                )
                            }
                        }
                    }
                }
            }

            // Appearance
            item(key = "appearance_section") {
                SettingsCard(title = "Appearance") {
                    val modes = listOf(
                        AppThemeMode.SYSTEM to "System",
                        AppThemeMode.LIGHT to "Light",
                        AppThemeMode.DARK to "Dark",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, (mode, label) ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                            ) { Text(label) }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Material You Dynamic Color", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Adapt palette from wallpaper on Android 12+",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.dynamicColorEnabled,
                            onCheckedChange = viewModel::setDynamicColorEnabled,
                        )
                    }
                }
            }

            // Data Portability & Analog Output
            item(key = "portability_section") {
                SettingsCard(title = "Data Portability & Analog Output") {
                    Text(
                        text = "Your workspace stays 100% local on-device. Back up or restore full JSON snapshots, export CSV spreadsheets, or print monochrome paper checklists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { jsonBackupLauncher.launch("cadence-backup-${LocalDate.now()}.json") },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_json_backup_button"),
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JSON Backup")
                        }
                        OutlinedButton(
                            onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_json_restore_button"),
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JSON Restore")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { csvExportLauncher.launch("cadence-tasks-${LocalDate.now()}.csv") },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_csv_export_button"),
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                        FilledTonalButton(
                            onClick = { viewModel.printChecklist(context) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_print_checklist_button"),
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print List")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            content()
        }
    }
}

@Composable
private fun DurationStepperRow(
    label: String,
    valueMinutes: Int,
    step: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilledTonalIconButton(
                onClick = { onChange((valueMinutes - step).coerceAtLeast(min)) },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp))
            }
            Text(
                text = "${valueMinutes}m",
                style = MaterialTheme.typography.titleSmall.tabular(),
                modifier = Modifier.widthIn(min = 44.dp),
            )
            FilledTonalIconButton(
                onClick = { onChange((valueMinutes + step).coerceAtMost(max)) },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}
