# Smart Notes AI — Native Android Application

> **Made with Google AI Studio — Hydrogen model**

A standalone, local-first AI-powered Android Notes & Personal Finance application built natively with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Room Database**, **Navigation Compose**, **Jetpack Glance**, **Android SpeechRecognizer**, and **Android NotificationListenerService**.

---

## Key Features

### 1. Notes, Notebooks & Nested Folders
- Create and delete notebooks, organize notes into nested folders and subfolders, search across notes, pin/favorite important notes, and track checklists and extracted deadlines.
- Optional **Bixby AI** note actions and Q&A routed through your own backend proxy (`BIXBY_PROXY_BASE_URL` in `local.properties`) with offline local fallback.

### 2. Smart Reminders
- Automatically groups reminders into **Overdue**, **Today**, **Upcoming**, and **Completed** with daily, weekly, and monthly recurrence options.

### 3. Smart Finance Manager (Debit-Only Auto-Routing)
- **Bank-Priority Routing:** Routes **ICICI Bank** payments to **Personal Expense** and **Kotak Mahindra Bank** payments to **Flat Expense** (even when paid via Google Pay, PhonePe, or Paytm). Accounts can be customized anytime via **Change Account**.
- **Strict Debit-Only Detection:** `FinanceRoutingEngine.isDebitTransaction` listens for outgoing debits (`debited`, `deducted`, `spent`, `withdrawn`, `sent Rs/INR/₹`, etc.) and ignores incoming credits, refunds, and *"paid you"* alerts—including bank formats such as `"Acct XX123 credited for Rs ...; SENDER debited"`.
- **Interactive Notification Categorization:** Both **ICICI Bank (Personal Expense)** (`Food`, `Shopping`, `Other`) and **Kotak Mahindra Bank (Flat Expense)** (`Food`, `Rent`, `Electricity`) prompt you right in the phone notification shade, with a 24-hour `WorkManager` timeout fallback.
- **Personal & Flat Category-Wise Spending:** Both **Personal Expense** and **Flat Expense** screens support **+ Add** (preset or custom categories), expandable transaction lists, and **Delete** at both the category and individual-entry level, plus month filtering.
- **Month-Wise Expenditure:** Add, edit, remove, or 1-click **Move to previous month** so early-month utility bills are attributed to the right billing cycle.

### 4. Smart Document Organizer & Smart Folders
- Native Android document picker (`OpenDocument`), document summaries, warranty expiry tracking, and keyword-based smart folder rules.

### 5. Customizable Home Screen Widget (Jetpack Glance)
- **Icon Quick Actions:** Vector **Edit**, **Add (+)**, and **Mic (Voice)** buttons with customizable background colors, icon colors, shapes (`circle`, `squircle`, `rounded`), and corner radius.
- **Size & Layout Presets:** Supports **`4x1` (4:1)** single-row strip layout, `2x2`, `4x2`, `4x3`, `4x4`, and **Custom** grid sizes (Cols 2–5 × Rows 1–5), plus Light/Dark themes, opacity slider, compact/expanded layouts, and notebook source filtering.

---

## Architecture & Tech Stack

- **Language & UI:** Kotlin 2.0, Jetpack Compose, Material 3
- **Architecture:** MVVM (`SmartNotesViewModel` + `SmartNotesRepository` + `StateFlow`)
- **Navigation:** Navigation Compose (`NavHost` + `smartnotes://` widget deep links)
- **Local Storage (On-Device):**
  - **Room SQLite (`smart_notes_ai.db`):** Stores notebooks, folders, notes, reminders, Smart Finance `transactions`, `bank_routing_rules`, `documents`, and `smart_folder_rules`.
  - **Jetpack DataStore:** `smart_notes_app_settings` and `smart_notes_widget_prefs`.
- **Home Screen Widget:** Jetpack Glance (`SmartNotesGlanceWidget`, `SmartNotesWidgetReceiver`, `WidgetVoiceRouterActivity`)
- **Background & System Services:** `NotificationListenerService`, `WorkManager`, `SpeechRecognizer`

---

## Project Structure

```text
SmartNotesAI-Android/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/smartnotes/ai/
│   │   ├── MainActivity.kt
│   │   ├── SmartNotesApplication.kt
│   │   ├── data/
│   │   │   ├── local/        # Room entities, DAO, database (v2), DataStore preferences
│   │   │   ├── remote/       # Optional Bixby backend proxy client
│   │   │   └── repository/   # SmartNotesRepository
│   │   ├── domain/           # FinanceRoutingEngine, VoiceCommandParser, DeadlineExtractor, SmartFolderEngine
│   │   ├── service/          # FinanceNotificationListenerService & 24h timeout worker
│   │   ├── ui/               # Compose screens, navigation, components, theme
│   │   ├── viewmodel/        # SmartNotesViewModel
│   │   └── widget/           # Jetpack Glance home screen widget & voice trampoline
│   └── res/                  # Drawables, widget provider XML, themes, strings
├── app/src/test/             # JUnit unit tests (FinanceRoutingEngineTest, VoiceAndDeadlineTest)
└── gradle/libs.versions.toml # Version catalog (AGP 8.7.3, Kotlin 2.0.21, Compose BOM)
```

---

## Building & Running

1. **Open in Android Studio** (Ladybug 2024.2 or newer) or build from CLI with JDK 17/21 and Android SDK 35.
2. *(Optional)* Create `local.properties` with your SDK path and optional AI proxy URL:
   ```properties
   sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
   BIXBY_PROXY_BASE_URL=https://your-backend.example.com
   ```
3. **Run unit tests & build debug APK:**
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
4. **Install onto a USB-connected Android phone:**
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
   The generated APK is located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Credits

- **Built with:** Google AI Studio (**Hydrogen** model)
