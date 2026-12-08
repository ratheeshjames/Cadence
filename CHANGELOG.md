# Changelog

All notable changes to **Cadence** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Automated GitHub Actions CI workflow (`.github/workflows/ci.yml`) verifying unit tests, Debug APK, and Release APK builds on every push and pull request.
- Automated GitHub Release workflow (`.github/workflows/release.yml`) publishing signed Release APK, Debug APK, and `SHA256SUMS.txt` checksums.
- Community documentation (`CONTRIBUTING.md`, `SECURITY.md`, issue templates, pull request template, and `.editorconfig`).

## [1.0.0] - 2026-12-08

### Added
- **Tasks & Projects:** Collapsing view switcher (`Today`, `Upcoming`, `Inbox`, `Undated`, `All`, and custom emoji-tagged Project tabs), persistent per-tab scratchpad notes, live 4-metric tabular telemetry strip, swipeable day-pager with overdue rollover, List & Kanban Board layouts, drag-and-drop ordering, and unlimited nested collapsible subtasks.
- **Natural-Language & Voice Quick Capture:** Pure-Kotlin inline parser for dates, times, durations, RRULE recurrence, priorities (`p1`–`p4`, `!`–`!!!`), `#Projects`, `@Tags`, and Pomodoro estimates (`~3p`), paired with Android `SpeechRecognizer` continuous voice dictation.
- **Calendar:** Switchable Day Timeline (Scheduled vs. Completed Focus Sessions), 3-day / 5-day Time-Blocking Grid, and Month Overview with slot-to-capture creation.
- **Pomodoro Focus Suite:** Pomodoro, Short Break, Long Break, and Stopwatch modes, Continuous Auto-Advance, Strict Focus Mode (Exit Warning, Flip-to-Focus accelerometer trigger, Distraction Counter), and a 100% offline procedural `AudioTrack` ambient soundscape engine (8 soundscapes).
- **Habits:** 7-day interactive back-fill strip, single-tap completion rings and quantitative counters, category grouping, and streak tracking.
- **Insights & Eisenhower Matrix:** Interactive 2x2 Eisenhower Priority Matrix alongside real-data focus KPIs, project time distribution donut, 7D/30D focus trends, 24-hour heatmap, and goal calendar.
- **Settings, Security & Data Portability:** AndroidX `BiometricPrompt` App Lock, Material You dynamic theming, daily reminders, Storage Access Framework JSON Backup & Restore, CSV Export, and monochrome native Print Checklist.
- **Release Hardening:** R8 minification, resource shrinking, and explicit ProGuard keep rules for Room, Hilt, `kotlinx.serialization`, and Biometric/Lifecycle components.
