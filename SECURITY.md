# Security Policy

## Local-First Security Architecture

Cadence is designed to minimize attack surface by keeping user data strictly on-device:

- **Zero Network Telemetry:** Core productivity data (tasks, habits, project notes, focus logs) is stored locally in Room SQLite and DataStore Preferences—never uploaded to third-party servers.
- **Biometric App Lock:** Optional app lock leverages AndroidX `BiometricPrompt` backed by Android hardware keystore / strong biometrics.
- **Scoped Data Portability:** JSON backups and CSV exports use Android's zero-permission Storage Access Framework (`CreateDocument` / `OpenDocument`) rather than broad external storage permissions.
- **Release Hardening:** Official release APKs are compiled with R8 code shrinking, obfuscation, resource shrinking, and published alongside `SHA256SUMS.txt` checksums.

## Supported Versions

Security fixes are applied to the latest release on the default branch.

| Version | Supported |
| :--- | :--- |
| Latest (`1.x`) | Yes |
| Older versions | No |

## Reporting a Vulnerability

If you discover a security vulnerability (for example, a biometric lock bypass, intent injection, or backup parsing issue):

1. **Do not open a public GitHub issue** with exploit details.
2. Use GitHub's **Private Vulnerability Reporting** under the repository's **Security -> Advisories** tab, or contact the repository maintainer directly.
3. Include affected app version, Android version, reproduction steps, and potential impact.

You can expect an acknowledgment within 72 hours and coordinated disclosure once a fix is released.
