# Cadence

**Cadence** (`com.studio.cadence`) is a local-first Android personal productivity, task orchestration, habit tracking, and Pomodoro focus application built with Kotlin, Jetpack Compose, and Material 3 Expressive. Every record stays on-device in SQLite via Room with zero cloud lock-in, zero telemetry, and zero mock data.

---

## Core Capabilities

- **Unified Tasks & Multi-View Projects:** Collapsing view switcher (`Today`, `Upcoming`, `Inbox`, `Undated`, `All`, and custom emoji-tagged Project tabs), persistent per-project scratchpad notes, 4-metric tabular telemetry strip, swipeable day-pager with one-tap overdue rollover, switchable **List** and **Kanban Board** views, unlimited-depth collapsible subtask trees, drag-and-drop manual ordering, and a unified Display & Filter modal sheet.
- **Natural-Language & Voice Quick Capture:** Real-time inline parser extracting dates (`tomorrow`, `next monday`, `in 3 days`, `2026-12-25`), times (`at 4:30pm`, `14:00`), durations (`for 45m`, `1.5h`), recurrence rules (`every weekday`, `every 2 weeks`, `after completion`), priorities (`p1`–`p4`, `!`–`!!!`), `#Projects`, `@Tags`, and Pomodoro estimates (`~3p`). Includes Android `SpeechRecognizer` continuous multi-sentence voice dictation with a live audio amplitude waveform and batch review cards.
- **Task Detail & Activity Inspector:** Full schedule editor (start/due dates, time slots, duration, due-date vs. completion-date recurrence), Eisenhower urgency/importance toggles, saved geofence place triggers (`Arrive`/`Depart`), Pomodoro target stepper, interactive nested subtask indentation, and a chronological notes & activity log.
- **Calendar (3 Switchable Views):**
  - **Day Timeline:** Interactive week-strip header, collapsible All-Day & Undated tray, and a 24-hour split timeline comparing **Scheduled Tasks** against **Completed Focus Sessions**.
  - **Multi-Day Time-Blocking Grid:** 3-day / 5-day scrollable hourly grid with duration-scaled task blocks and a live current-time indicator line.
  - **Month Overview Grid:** Full monthly grid with color-coded task pills and an interactive daily agenda below.
  - Tapping any empty hour slot opens Quick Capture pre-filled with that exact date and start time.
- **Pomodoro Focus Suite & Offline Ambient Soundscapes:**
  - Pin any pending task (with live Pomodoro pip tracking) or run free focus sessions across **Pomodoro**, **Short Break**, **Long Break**, and **Stopwatch** modes with optional **Continuous Auto-Advance** and `FLAG_KEEP_SCREEN_ON`.
  - **100% Offline Procedural Audio Engine (`AudioTrack`):** Real-time synthesized **Brown Noise**, **Pink Noise**, **White Noise**, **Rain**, **Ocean Waves**, **Forest Wind**, **Fireplace**, and **60 BPM Metronome** without external media dependencies.
  - **Strict Focus Mode:** Keep Screen Awake, Exit-Attempt Warning Dialog, Accelerometer Flip-Phone face-down focus trigger (`Sensor.TYPE_ACCELEROMETER`), and Distraction Counter.
- **Quantitative Habit Tracker:** Interactive 7-day calendar strip for inspection and back-filling, category-grouped cards supporting both single-tap completion rings and quantitative targets (e.g., `0 / 3 Cups`, `0 / 20 Pages`), streak computation, and custom weekday/reminder configuration.
- **Insights & Eisenhower Priority Matrix:**
  - Interactive 2x2 **Eisenhower Matrix** (Quadrants I–IV) with inline check-off and quadrant-tagged quick creation.
  - **Real-Data Focus Analytics:** Summary KPI cards (Total Focus Hours, Completed Pomodoros, Tasks Completed, Active Streak), Project Time Distribution donut chart, 7-day / 30-day Daily Focus Trend bar chart, 24-hour Focus Heatmap & Today Gantt timeline, and Monthly Focus Goal Calendar.
- **Settings, Security & Data Portability:**
  - **Biometric App Lock** via AndroidX `BiometricPrompt`.
  - Customizable Pomodoro durations, daily focus goal, theme mode (`System` / `Light` / `Dark`), Material You dynamic color toggle, and exact alarm daily reminders (`AlarmManager` + `BroadcastReceiver`).
  - Full **JSON Backup & Restore** via Storage Access Framework (`CreateDocument` / `OpenDocument`), **CSV Task Export**, and **Native Print Checklist** via Android `PrintManager` (monochrome printable layout).

---

## Architecture & Tech Stack

Cadence follows clean unidirectional MVVM with reactive Kotlin `Flow` / `StateFlow` pipelines:

- **Language & Build:** Kotlin (`2.4.21`), Android Gradle Plugin `9.1.1` (built-in Kotlin compilation), KSP, JDK 21 (`temurin`), `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.
- **UI & Design System:** Jetpack Compose + Material 3 Expressive (`NavigationSuiteScaffold`, damped spring physics, bundled `Plus Jakarta Sans` & `Inter` with `fontFeatureSettings = "tnum"` tabular numerals, dynamic Material You + warm-neutral fallback palette).
- **Navigation:** Navigation Compose with type-safe `@Serializable` routes (`kotlinx.serialization`).
- **Persistence:** Local-first Room (`2.7.1`, `exportSchema = false`) with normalized relational entities and DataStore Preferences (`1.1.7`).
- **Dependency Injection & Background:** Hilt (`2.59.2`) with `hilt-navigation-compose`, WorkManager (`2.10.1`), AndroidX Biometric (`1.2.0-alpha05`), and `AlarmManager`.

---

## Local Build & Testing

### Prerequisites
- **JDK 21** (Temurin recommended)
- **Android SDK** with API 36 platform installed

### Build Debug & Release APKs
```bash
# Compile and package debug APK
./gradlew :app:assembleDebug

# Run local JVM unit tests (including natural-language parser suite)
./gradlew :app:testDebugUnitTest

# Build R8-minified release APK (provide signing environment variables)
KEYSTORE_PATH=/path/to/release.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
./gradlew :app:assembleRelease
```

---

## Automated GitHub Releases Setup

This repository includes `.github/workflows/release.yml`, which automatically runs tests, compiles a signed R8-minified release APK, renames it to `Cadence-<tag>-release.apk`, and publishes a GitHub Release with auto-generated notes.

### Optional Signing Secrets
To sign official releases with your persistent release keystore, add the following **Repository Secrets** under **Settings -> Secrets and variables -> Actions**:

| Secret | Description |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded `.jks` / `.p12` keystore (`base64 -w 0 release.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Signing key alias (use `upload` for the default Gradle configuration) |
| `KEY_PASSWORD` | Private key password |

> **Zero-Config Fallback:** If `KEYSTORE_BASE64` is not configured, the workflow generates a fresh ephemeral PKCS12 keystore on-the-fly with `keytool` so CI always produces a valid, installable v2/v3-signed release APK out of the box.

### Triggering a Release
Push a semantic version tag starting with `v`:

```bash
git tag v1.0.0
git push origin v1.0.0
```

You can also trigger a manual release build from the **Actions** tab using **Run workflow** (`workflow_dispatch`).

---

## License

Licensed under the [MIT License](LICENSE).
