# RotaryNairobis Android App

An offline-first, native Android application built for the **Rotary Club of Nairobi South** (RCNS). The application synchronizes dynamically with the livesite [rotarynairobis.com](https://rotarynairobis.com) to present event updates, timelines, rosters, and educational resources.

Designed under the architectural principles of **Simple Made Easy**, the app implements a unidirectional data stream from a pre-populated local SQLite database powered by SQLDelight, backed by WorkManager background sync.

---

## 🎨 Design System & UI Aesthetics
The interface implements the premium **Obsidian + Gold** styling:
* **Backgrounds**: Deep translucent obsidian layers (`ObsidianBg` / `PanelBg`) with custom blur and glassmorphism styling.
* **Accents**: Warm copper gold highlighting (`StaticCopperGold`) for headings, primary borders, and status cues.
* **Layouts**: Responsive grid list formats and expandable drawers containing nested structural insights.

---

## 🚀 Core Features

### 1. Incremental Sync Routine
* Reads local maximum transaction IDs (`max_tx_id`) for posts and media.
* Interacts with `/api/sync` on the livesite to perform atomic, transaction-based ledger updates.
* Automatically schedules background sync routines using WorkManager, respecting device constraints (network connection status, low battery states).

### 2. Dual-Key Event Deduplication
* Restricts SQL join duplication by tracking unique database IDs alongside normalized message texts.
* Limits fallback heuristic keyword date matching to the first 6 posts in the feed (`index < 6`), preventing older historical records from cluttering the upcoming events feed.

### 3. Interactive About Page
Renders the complete set of Rotary International principles and club machinery:
* **The Four-Way Test**: Expandable questions exposing overview, key facts, why it matters, and district connections.
* **Avenues of Service**: Deep-insight tabs matching the five primary channels of service.
* **Areas of Focus**: Interactive cards containing detailed descriptions and tips.
* **Club Leadership & Committees**: Exposes the 7 core committees and their achievements.
* **District Transition Details**: Describes the July 1, 2026 geographic reorganization of District 9212 into Districts 9215 and 9216.

---

## 🛠️ Technology Stack
* **UI Framework**: [Jetpack Compose](https://developer.android.com/compose) (Declarative UI)
* **Local Storage**: [SQLDelight](https://cashapp.github.io/sqldelight/) (Type-safe SQL mapping)
* **Sync Engine**: [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) (Constraint-aware background tasks)
* **Image Loading**: [Coil Compose](https://coil-kt.github.io/coil/) (Asynchronous image loading)
* **Testing**: [JUnit4](https://junit.org/junit4/)

---

## 💻 Building & Running Locally

### Prerequisites
* JDK 17 or higher (configured in `JAVA_HOME`)
* Android SDK CommandLineTools

### Compile and Build Debug APK
To compile the source code and generate the debug APK:
```bash
JAVA_HOME=/path/to/openjdk ./gradlew assembleDebug
```
The output APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### Install and Run on Device
With USB debugging enabled and your Android device connected:
```bash
JAVA_HOME=/path/to/openjdk ./gradlew installDebug
```

### Run Unit Tests
To execute all local JVM unit tests:
```bash
JAVA_HOME=/path/to/openjdk ./gradlew test
```

---

## 📚 Documentation Catalog
* [gap_analysis.md](file:///Users/moe/Desktop/rcns%20app/docs/gap_analysis.md): A detailed Rich Hickey gap analysis comparing current mobile features to the livesite implementation.
* [learnings.md](file:///Users/moe/Desktop/rcns%20app/learnings.md): Chronological logs of build warnings, compiler constraints, and JVM test resolution findings.
* [patterns.md](file:///Users/moe/Desktop/rcns%20app/patterns.md): Architectures, lifecycle handlers, and database patterns applied in this codebase.
