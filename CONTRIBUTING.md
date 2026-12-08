# Contributing to Cadence

Thank you for your interest in contributing to **Cadence**!

## Development Setup

1. **Install JDK 21** (Eclipse Temurin recommended) and Android SDK with API 36.
2. **Fork and clone** the repository:
   ```bash
   git clone https://github.com/<your-username>/Cadence.git
   cd Cadence
   ```
3. **Decode the local debug keystore** (required once on a fresh clone for debug APK packaging):
   ```bash
   tr -d '\n\r ' < debug.keystore.base64 | base64 --decode > debug.keystore
   ```
4. **Verify your local build and unit tests**:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```

## Architectural Guidelines

- **Local-First & Privacy-Preserving:** All core functionality must work 100% offline with Room and DataStore. Never introduce hidden telemetry, analytics SDKs, or cloud-only gates.
- **Unidirectional MVVM:** Expose UI state via `StateFlow` in Hilt `@HiltViewModel` classes and consume it with `collectAsStateWithLifecycle()`.
- **Material 3 Expressive & Accessibility:** Use `MaterialTheme.colorScheme` (no hardcoded screen colors), preserve edge-to-edge `WindowInsets`, keep interactive touch targets at least `48.dp`, and provide `contentDescription` for non-decorative icons.
- **AGP 9 Build Rules:** Do not re-add `org.jetbrains.kotlin.android` (AGP 9 compiles Kotlin natively). Keep ProGuard rules in `app/proguard-rules.pro` updated when adding new `@Serializable` or Room/Hilt types.
- **Zero Mock Data:** Never ship placeholder or dummy datasets inside production code.

## Pull Request Process

1. Create a descriptive feature or fix branch (`feat/kanban-swimlanes`, `fix/recurrence-dst`).
2. Add or update pure-JVM unit tests under `app/src/test/java/com/studio/cadence/` for domain logic changes.
3. Run the verification suite before opening your PR:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```
4. Update `CHANGELOG.md` under `[Unreleased]` for user-facing changes.
5. Open a Pull Request using the PR template and ensure all GitHub Actions CI checks pass.
