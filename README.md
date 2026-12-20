# StudySphere 2.0

StudySphere 2.0 is an offline-first native Android study companion built with Kotlin, Jetpack Compose, Material 3, Room Database, DataStore Preferences, Navigation Compose, Kotlin Serialization, and optional user-provided Google Gemini AI tutoring.

## Architecture & Offline-First Design

- **Local Persistence**: All student accounts, subjects, lessons, quizzes, quiz history, smart notes, tasks, calendar events, Pomodoro focus sessions, achievements, and activity logs are stored strictly on-device in Room SQLite (`studysphere_local.db`) and DataStore Preferences.
- **Zero Cloud Backend**: No Firebase Authentication, Firestore, Realtime Database, Storage, or external backend servers are used.
- **Local Account Security**: Passwords are salted and hashed with `PBKDF2WithHmacSHA256` (100,000 iterations) via `PasswordHasher`. Uninstalling the app or clearing app data removes locally stored accounts and data unless exported as a JSON backup.
- **Optional Gemini AI (BYOK)**: Students can optionally configure their own Gemini API key in **Settings -> Gemini API Settings**. Keys are encrypted locally with Android Keystore AES-256-GCM, masked after saving, never included in JSON backups, and sent over HTTPS directly to `generativelanguage.googleapis.com`.
  - *Security Note*: A Gemini API key stored on a mobile device can potentially be extracted on a compromised device. User-provided keys are for personal-use convenience; production multi-user deployments require a backend proxy.

## Core Modules

- `core/` — Theme, custom Google Fonts, reusable Glass/Chart UI components, `PasswordHasher`, `SecureKeyVault`, `PreferencesManager`, `NotificationHelper`, bilingual `AppStrings` (English & Afaan Oromoo)
- `data/` — 13 Room entities with foreign keys & indices, DAOs, `MIGRATION_1_2`, transactional `SampleDataSeeder`, `GeminiApiService`, `BackupManager` (SAF JSON export/import), and repositories
- `features/` — Splash, Onboarding, Local Register/Login, Dashboard, Subjects & Lessons, Quiz Center/Play/Results, Timestamp-based Pomodoro Timer, Auto-saving Smart Notes, Task Manager, Monthly/Weekly Study Calendar, AI Learning Assistant, Gemini API Config, Analytics, Achievements, Profile, Settings, and Backup & Restore

## Build & Run Instructions

1. Open the project in **Android Studio** (AGP 9.1+, JDK 11+).
2. Sync Gradle (`./gradlew tasks`).
3. Run unit & Robolectric tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. Build debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
5. Build release APK / App Bundle:
   ```bash
   ./gradlew :app:assembleRelease
   ./gradlew :app:bundleRelease
   ```
