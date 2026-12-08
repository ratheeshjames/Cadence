# Cadence

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/Target%20SDK-36-0F9D58)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)

**Cadence** (`com.studio.cadence`) is a local-first Android personal productivity, task orchestration, habit tracking, and Pomodoro focus application built with **Kotlin**, **Jetpack Compose**, and **Material 3 Expressive**.

Every task, habit, project note, and focus session stays 100% on-device in SQLite via Room—with **no account wall, no cloud lock-in, no ads, and no analytics telemetry**.

---

## Table of Contents

- [Features](#features)
- [Download & Install](#download--install)
- [Verified Toolchain & Compatibility](#verified-toolchain--compatibility)
- [Architecture & Project Structure](#architecture--project-structure)
- [Local Build & Testing](#local-build--testing)
- [GitHub Actions CI & Automated Releases](#github-actions-ci--automated-releases)
- [Permissions & Privacy](#permissions--privacy)
- [Contributing & Security](#contributing--security)
- [License](#license)

---

## Features

### 1. Tasks & Multi-View Project Orchestration
- **Smart Views & Custom Tabs:** Switch across `Today`, `Upcoming`, `Inbox`, `Undated`, `All`, or unlimited custom emoji-tagged Project tabs with persistent per-tab scratchpad notes.
- **Live Telemetry Strip:** Compact tabular (`tnum`) metrics showing **Estimated Time**, **Remaining Tasks**, **Elapsed Focus Time**, and **Completed Tasks**.
- **Day Pager & Overdue Rollover:** Swipe smoothly between Yesterday, Today, Tomorrow, and upcoming days, with one-tap rollover for unfinished overdue tasks.
- **List & Kanban Board Layouts:** Switch between sectioned Lists (with manual drag-and-drop ordering and unlimited nested collapsible subtasks) and horizontal Kanban Board columns via the M3 Expressive Display & Filter bottom sheet.

### 2. Natural-Language & Voice Quick Capture
- **Inline Natural-Language Parser:** Automatically extracts dates (`tomorrow`, `next monday`, `in 3 days`, `2026-12-25`), times (`at 4:30pm`, `14:00`), durations (`for 45m`, `1.5h`), recurrence (`every weekday`, `every 2 weeks`, `after completion`), priorities (`p1`–`p4`, `!`–`!!!`), `#Projects`, `@Tags`, and Pomodoro estimates (`~3p`).
- **Continuous Voice Dictation:** Android `SpeechRecognizer` integration with a live audio amplitude waveform and batch review cards for multi-sentence capture.
- **Task Inspector:** Full schedule editor, due-date vs. completion-date RRULE recurrence, Eisenhower urgency/importance flags, saved geofence place triggers (`Arrive`/`Depart`), Pomodoro stepper, nested subtasks, and chronological activity log.

### 3. Calendar (3 Switchable Views)
- **Day Timeline:** Interactive week-strip header, collapsible All-Day & Undated tray, and a 24-hour split timeline comparing **Scheduled Tasks** against **Completed Focus Sessions**.
- **Multi-Day Time-Blocking Grid:** 3-day / 5-day scrollable hourly grid with duration-proportional task blocks and a live current-time indicator line.
- **Month Overview:** Full monthly calendar displaying color-coded task pills with an interactive daily agenda below.
- Tap any empty hour slot to open Quick Capture pre-filled with that exact date and time.

### 4. Pomodoro Focus Suite & Offline Ambient Soundscapes
- **Four Timer Modes:** **Pomodoro**, **Short Break**, **Long Break**, and **Stopwatch**, with pinned task Pomodoro pip progress (`2/4`), optional **Continuous Auto-Advance**, and `FLAG_KEEP_SCREEN_ON`.
- **100% Offline Procedural Audio Engine (`AudioTrack`):** Real-time synthesized **Brown Noise**, **Pink Noise**, **White Noise**, **Rain**, **Ocean Waves**, **Forest Wind**, **Fireplace**, and **60 BPM Metronome**—zero bundled audio bloat or network streaming.
- **Strict Focus Mode:** Keep Screen Awake, Exit-Attempt Warning Dialog, Accelerometer **Flip-to-Focus** (`Sensor.TYPE_ACCELEROMETER`), and Distraction Counter.

### 5. Quantitative Habit Tracker
- Interactive 7-day back-fill strip for logging past days.
- Category-grouped cards supporting both single-tap completion rings and quantitative targets (e.g., `0 / 3 Cups`, `0 / 20 Pages`), streak computation, and custom weekday/reminder schedules.

### 6. Insights & Eisenhower Priority Matrix
- **2x2 Eisenhower Matrix:** Interactive Quadrants I–IV with inline check-off and quadrant-tagged quick creation.
- **Real-Data Analytics:** Summary KPI cards (Total Focus Hours, Completed Pomodoros, Tasks Completed, Active Streak), Project Time Distribution donut chart, 7D / 30D Daily Focus Trend bars, 24-hour Focus Heatmap & Today Gantt timeline, and Monthly Focus Goal Calendar.

### 7. Security, Customization & Data Portability
- **Biometric App Lock** via AndroidX `BiometricPrompt`.
- Customizable Pomodoro intervals, daily focus goals, Light/Dark/System themes, Material You dynamic color toggle, and daily reminders (`AlarmManager` + `BroadcastReceiver`).
- Full **JSON Backup & Restore** via Storage Access Framework (`CreateDocument` / `OpenDocument`), **CSV Task Export**, and **Native Monochrome Print Checklist** via Android `PrintManager`.

---

## Download & Install

1. Open the [**Releases**](../../releases) page on GitHub.
2. Download the latest **`Cadence-vX.Y.Z-release.apk`** (recommended for daily use—R8-minified and signed) or **`Cadence-vX.Y.Z-debug.apk`** (for testing/diagnostics).
3. *(Optional)* Verify file integrity against the attached **`SHA256SUMS.txt`**:
   ```bash
   sha256sum -c SHA256SUMS.txt
   ```
4. Install the APK on any Android **8.0 (API 26)** or newer device (enable *Install unknown apps* if prompted).

> **Upgrading:** When repository signing secrets are configured, every official release is signed with the same persistent certificate so newer versions install seamlessly over older versions without losing local Room data.

---

## Verified Toolchain & Compatibility

These exact versions are pinned in the repository and verified on GitHub Actions `ubuntu-latest`:

| Component | Version | Notes |
| :--- | :--- | :--- |
| **JDK** | `21` (Eclipse Temurin) | Required for Gradle 9 & AGP 9 |
| **Gradle Wrapper** | `9.3.1` | Pinned in `gradle/wrapper/gradle-wrapper.properties` |
| **Android Gradle Plugin (AGP)** | `9.1.1` | Native built-in Kotlin compilation |
| **Kotlin** | `2.4.21` | Compose Compiler & Serialization plugins aligned |
| **KSP** | `2.3.14` | Room & Hilt annotation processing |
| **Compile / Target SDK** | `36` (`minorApiLevel = 1`) | Auto-provisioned cleanly on `ubuntu-latest` |
| **Min SDK** | `26` (Android 8.0 Oreo) | Native `java.time` support without desugaring |
| **Compose BOM** | `2025.12.00` | Material 3 + Adaptive Navigation Suite |
| **Room / DataStore** | `2.7.1` / `1.1.7` | Local-first SQLite + Preferences |
| **Hilt / WorkManager** | `2.59.2` / `2.10.1` | DI graph & background scheduling |

---

## Architecture & Project Structure

Cadence follows unidirectional **MVVM** with Kotlin Coroutines, `Flow` / `StateFlow`, and `collectAsStateWithLifecycle()`:

```text
app/src/main/java/
├── com/example/
│   ├── CadenceApplication.kt       # @HiltAndroidApp + WorkManager configuration
│   ├── MainActivity.kt             # Edge-to-edge FragmentActivity + BiometricPrompt lock gate
│   └── ui/
│       ├── CadenceApp.kt           # NavigationSuiteScaffold + type-safe @Serializable routes
│       └── theme/                  # Material 3 Expressive palette, shapes & bundled typography
└── com/studio/cadence/
    ├── data/                       # Room database, entities, DAOs, repositories, DataStore prefs
    ├── di/                         # Hilt modules
    ├── domain/
    │   ├── parser/                 # Pure-Kotlin natural-language task parser
    │   └── recurrence/             # RRULE recurrence advancer (due-date & completion-date)
    ├── platform/                   # AlarmManager reminder receiver + SAF JSON/CSV/Print portability
    └── ui/
        ├── tasks/                  # TasksScreen, DisplayFilterSheet, QuickCaptureSheet, TaskDetailSheet
        ├── calendar/               # Day Timeline, 3/5-Day Grid, Month Overview
        ├── focus/                  # FocusScreen, FocusViewModel, AmbientSoundEngine (AudioTrack)
        ├── habits/                 # HabitsScreen, HabitsViewModel
        ├── insights/               # InsightsScreen, Eisenhower Matrix, Canvas analytics
        └── settings/               # SettingsScreen, Biometric & Portability controls
```

---

## Local Build & Testing

### Prerequisites
- **JDK 21** (Eclipse Temurin recommended)
- **Android SDK** with API 36 installed (Gradle/AGP automatically resolves SDK components when licenses are accepted)

### Commands
```bash
# 1. Provision local debug.keystore (first time on a fresh clone)
tr -d '\n\r ' < debug.keystore.base64 | base64 --decode > debug.keystore

# 2. Run pure-JVM unit tests (natural-language parser & recurrence calculator)
./gradlew :app:testDebugUnitTest

# 3. Build Debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleDebug

# 4. Build signed, R8-minified Release APK -> app/build/outputs/apk/release/app-release.apk
KEYSTORE_PATH=/path/to/release.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
./gradlew :app:assembleRelease
```

---

## GitHub Actions CI & Automated Releases

This repository ships with two zero-config GitHub Actions workflows tested on `ubuntu-latest`:

### 1. Continuous Integration (`.github/workflows/ci.yml`)
Runs on every push or pull request to `main` / `master` (and manually via **Actions -> Run workflow**):
- Runs all JVM unit tests (`:app:testDebugUnitTest`) and uploads HTML test reports if any test fails.
- Automatically provisions `debug.keystore` and builds the **Debug APK** (`:app:assembleDebug`).
- Builds the R8-minified **Release APK** (`:app:assembleRelease`).
- Uploads both `Cadence-debug-apk` and `Cadence-release-apk` as downloadable workflow artifacts (14-day retention).

### 2. Automated GitHub Releases (`.github/workflows/release.yml`)
Runs whenever you push a version tag matching `v*` or trigger it manually via **workflow_dispatch**:
- Executes the unit test suite, builds both **Release** and **Debug** APKs, generates `SHA256SUMS.txt`, and publishes a GitHub Release with auto-generated release notes and attached files:
  - `Cadence-<tag>-release.apk`
  - `Cadence-<tag>-debug.apk`
  - `SHA256SUMS.txt`

#### Configure Persistent Release Signing (Recommended)
Generate a release keystore once on your machine:
```bash
keytool -genkeypair -v -storetype PKCS12 \
  -keystore cadence-release.jks \
  -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```
Encode it to base64:
```bash
base64 -w 0 cadence-release.jks
```
Then add these secrets under **Settings -> Secrets and variables -> Actions**:

| Secret | Required | Description |
| :--- | :--- | :--- |
| `KEYSTORE_BASE64` | Optional | Base64-encoded `.jks` or `.p12` keystore |
| `KEYSTORE_PASSWORD` | If keystore set | Keystore store password |
| `KEY_ALIAS` | Optional | Signing key alias (any alias works—the workflow automatically maps it to `upload` in the temporary runner copy without modifying your keypair) |
| `KEY_PASSWORD` | Optional | Private key password (defaults to `KEYSTORE_PASSWORD` if omitted) |

> **Zero-Config Fallback:** If `KEYSTORE_BASE64` is not set, the workflow generates an ephemeral PKCS12 keystore on the runner so CI and preview releases always succeed out of the box.

#### Publish a New Release
```bash
git tag v1.0.0
git push origin v1.0.0
```
Or run **Actions -> Build & Publish Android Release -> Run workflow** directly in GitHub.

---

## Permissions & Privacy

Cadence requests only minimal, feature-scoped permissions:

| Permission | Purpose |
| :--- | :--- |
| `POST_NOTIFICATIONS` | Optional task, habit, and daily focus reminders (Android 13+) |
| `RECORD_AUDIO` | Optional on-device voice Quick Capture via Android `SpeechRecognizer` |
| `USE_BIOMETRIC` | Optional Biometric App Lock via `BiometricPrompt` |
| `VIBRATE` | Subtle haptic feedback for timers and completions |
| `SCHEDULE_EXACT_ALARM` / `RECEIVE_BOOT_COMPLETED` | Reliable local reminders across device reboots |

No user data ever leaves your device unless you explicitly export a JSON backup or CSV file via the Android Storage Access Framework.

---

## Contributing & Security

- Read [CONTRIBUTING.md](CONTRIBUTING.md) for development guidelines and pull request expectations.
- Read [SECURITY.md](SECURITY.md) for vulnerability reporting and security architecture details.
- See [CHANGELOG.md](CHANGELOG.md) for release history.

---

## License

Cadence is open-source software licensed under the [MIT License](LICENSE).
