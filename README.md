# Smart Notes AI

A standalone Android Notes and Personal Finance application built with Kotlin, Jetpack Compose and Material 3.

Smart Notes AI aims to bring note-taking, intelligent reminders, expense tracking and AI-powered productivity features together in one application.

> **Project Status:** Early Development

## Features

### 1. Notes and Organization
- Create, edit and delete notes.
- Organize notes using notebooks, folders and nested folders.
- Search across notes.
- Pin and favorite important notes.
- Create checklists and track deadlines.

### 2. AI Assistant
- AI-assisted note summarization and question answering.
- Intelligent assistance for organizing information.
- Backend-based AI integration.
- Secure API architecture without embedding API secrets in the APK.

*Note: AI functionality requires a separately configured backend.*

### 3. Smart Reminders
- Organize reminders into Overdue, Today, Upcoming and Completed.
- Support recurring daily, weekly and monthly reminders.
- Track deadlines and tasks.

### 4. Smart Finance Manager
Organize expenses into two ledgers:

- **Personal Expense:** Default routing for configured ICICI Bank transactions.
- **Flat Expense:** Default routing for configured Kotak Mahindra Bank transactions.

Additional functionality:
- Debit-only notification detection.
- Transaction categorization prompts.
- Custom expense categories.
- Monthly expenditure tracking.
- Transaction editing and deletion.
- 24-hour fallback categorization for supported notification flows.

*Important: Transaction detection relies on Android notification access and notification-text parsing. It does not connect directly to bank APIs or access UPI credentials. Detection accuracy depends on notification formats and should be verified by the user.*

### 5. Smart Document Organizer
- Select documents through the Android document picker.
- Organize documents using smart folder rules.
- Support document-related productivity features.

### 6. Customizable Home Screen Widget

Built using Jetpack Glance.

- Live notes preview.
- Edit, Add and Voice quick actions.
- Customizable button and icon colors.
- Custom shapes and corner radius.
- Light and dark themes.
- Multiple widget layouts and sizes.
- Notebook filtering.

## Technology Stack

| Component | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design | Material 3 |
| Architecture | MVVM |
| Database | Room / SQLite |
| Preferences | Jetpack DataStore |
| Navigation | Navigation Compose |
| Widget | Jetpack Glance |
| Background Tasks | WorkManager |
| Voice Input | Android SpeechRecognizer |
| Finance Detection | NotificationListenerService |

## Project Structure

```text
Smart-Notes-Ai/
├── app/
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/smartnotes/ai/
│       │   │   ├── data/
│       │   │   ├── domain/
│       │   │   ├── service/
│       │   │   ├── ui/
│       │   │   ├── viewmodel/
│       │   │   └── widget/
│       │   └── res/
│       └── test/
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```

## Requirements

- Android Studio (recent stable version).
- JDK 17.
- Android SDK Platform 35.
- Minimum Android version: Android 8.0 (API 26).

## Build and Installation

Clone the repository:

```bash
git clone https://github.com/SuyashMathur-bit/Smart-Notes-Ai.git
cd Smart-Notes-Ai
```

Open the project in Android Studio and allow Gradle synchronization to complete.

Build and run tests on Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

Build on macOS/Linux:

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK will normally be generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected Android device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Optional AI Backend

The application supports a configurable AI backend through `BIXBY_PROXY_BASE_URL`.

Configure it in the root `local.properties` file:

```properties
BIXBY_PROXY_BASE_URL=https://your-backend.example.com
```

The backend must implement the API contract expected by the application.

Never commit API keys or private credentials to GitHub.

## Permissions

Certain features require explicit Android permissions:

- Microphone access for voice input.
- Notification permission for reminders and alerts.
- Notification Access for transaction detection.

The user remains in control of these permissions.

## Privacy and Data

- Notes and financial records are designed to be stored locally using Room.
- AI requests may transmit user-selected content to the configured backend.
- Notification parsing operates on notifications after the user enables Notification Access.
- The application is independent of Samsung Notes and does not access its private database or automatically synchronize its contents.

Back up important records before testing development builds.

## Development Goals

- Improve note-taking and organization.
- Develop reliable AI-powered note assistance.
- Improve transaction detection and categorization.
- Expand widget customization.
- Improve Android performance and reliability.

## Credits

- **Google Gemini (Neon model):** Assisted in generating and developing the initial project implementation.
- **Google AI Studio:** Used as the AI-assisted development environment.
- **Android and Jetpack:** Application development frameworks and libraries.

