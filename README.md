# Flash IQ

**Flash IQ** is a cross-platform classroom flashcard and spaced-repetition study platform for **Android** and **Web**, powered by **Firebase Authentication** and **Cloud Firestore**.

Teachers create subject decks, organize students into class sections, import cards from spreadsheets, and assign material in one tap. Students study assigned decks across phone and desktop with interactive swipe cards, a 5-box **Leitner spaced-repetition** scheduler, auto-generated **multiple-choice quizzes**, **daily goals & streaks**, **study reminders**, and an **Android home-screen widget**—with real-time cloud sync and offline support.

---

## Features

### For Students
- **Interactive Flashcard Study** — Tap (or press `Space` on Web) to flip cards, swipe right (`→`) for *Know* and swipe left (`←`) for *Still learning*, reveal optional hints (`H`), and star cards (`S`) for focused review.
- **Leitner Spaced Repetition (SRS)** — Cards move across 5 Leitner boxes with expanding review intervals (`1 → 3 → 7 → 14 → 30` days), surfacing due cards automatically in **Due Today**.
- **Multiple-Choice Quizzes** — Auto-generated 4-option quizzes built from each deck's answers (with `1–4` and `Enter` keyboard shortcuts on Web) that feed directly into spaced-repetition mastery.
- **Flexible Study Modes** — Study **Due Cards**, **All Cards**, **Still Learning**, **Starred**, or **Shuffle**, and pin priority decks to the top of your home view.
- **Daily Goals, Streaks & Reminders** — Choose a daily study target (`10`, `20`, `30`, or `50` cards/day), build consecutive-day streaks, and schedule daily Android notifications (*Morning*, *Afternoon*, *Evening*, or *Night*).
- **Android Home-Screen Widget** — Glanceable home-screen widget displaying an assigned flashcard and your remaining due count for the day.

### For Teachers (Administrators)
- **Deck & Curriculum Management** — Build subject decks with custom color accents, icons, descriptions, and optional due dates; reorder cards and preview any deck from a student's perspective.
- **Rich Card Editor** — Author question/answer pairs with optional hints and compressed card images, use **Save & Add Another** for rapid deck creation, duplicate cards, or move cards across decks.
- **Class Groups & Targeted Assignment** — Organize students into class sections and assign individual flashcards or entire decks to specific students or whole groups at once.
- **CSV / Spreadsheet Import & Export** — Bulk-import cards by pasting spreadsheet rows or uploading `.csv` files, and export decks to `.csv` for backup or sharing.

### Cross-Platform, Offline & Personalization
- **Real-Time Sync + Offline First** — Accounts, decks, groups, card assignments, and study progress (`progress/{userId}`) sync between Android and Web via Cloud Firestore, while persistent offline caching keeps the app usable without a connection.
- **Adaptive Design System** — Unified iOS-inspired interface on Jetpack Compose and React featuring **Automatic / Light / Dark** modes, selectable accent colors, **4 text-size scales**, high-refresh-rate (`90/120 Hz`) rendering on Android, and a guided onboarding tour.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Android (`app/`)** | Kotlin 2.2, Jetpack Compose, Navigation Compose, ViewModel + Coroutines/Flow, AppWidget (`RemoteViews`), `AlarmManager` reminders (Min SDK 24 · Target SDK 37) |
| **Web (`web/`)** | React 18, TypeScript 5.6, Vite 5, React Router 6, Lucide Icons, custom CSS theme tokens |
| **Backend & Sync** | Firebase Authentication (Email/Password), Cloud Firestore (real-time listeners + offline persistence) |

---

## Project Structure

```text
Flash-IQ/
├── app/                                   # Native Android application (Kotlin + Jetpack Compose)
│   └── src/main/
│       ├── java/com/example/prelimproject/
│       │   ├── models/                    # Domain models, Firestore repositories & ViewModels (SRS, Groups, Users)
│       │   ├── navigation/                # Compose NavHost, transitions & Firebase setup guard
│       │   ├── platform/                  # Home-screen AppWidget, daily AlarmManager reminders & network monitor
│       │   ├── screens/                   # Student, Admin, Study, Quiz, Onboarding & Settings screens
│       │   └── ui/                        # Custom theme tokens, typography & reusable UI components
│       └── res/                           # Adaptive icons, widget layouts & XML resources
├── web/                                   # Companion Web application (React + TypeScript + Vite)
│   ├── src/
│   │   ├── data/                          # Firestore store & synced Leitner SRS progress engine
│   │   ├── pages/                         # Auth, Onboarding, Settings, Student & Admin views
│   │   └── ui/                            # Shared web UI kit & animated backgrounds
│   └── README.md                          # Web-specific setup & Firebase Hosting deployment guide
├── build.gradle.kts                       # Root Gradle build configuration
└── gradle/libs.versions.toml              # Gradle version catalog
```

---

## Getting Started

Both the Android and Web apps connect to the **same Firebase project** (and both display an in-app setup guide if run before Firebase credentials are configured).

### 1. Configure Firebase
1. Create a project in the [Firebase Console](https://console.firebase.google.com/).
2. Enable **Authentication → Sign-in method → Email/Password**.
3. Create a **Cloud Firestore** database.

> **Role assignment:** The **first account** to register in a fresh Firestore database is automatically granted the `ADMIN` (teacher) role; subsequent accounts register as `STUDENT`.

### 2. Run the Android App
1. In Firebase Console → **Project settings → Your apps**, register an **Android app** with package name `com.example.prelimproject`.
2. Download `google-services.json` and place it at:
   ```text
   app/google-services.json
   ```
   *(This file is git-ignored so credentials stay local.)*
3. Open the repository root in **Android Studio** and run the `app` configuration on a device or emulator (API 24+), or build from the terminal:
   ```powershell
   .\gradlew assembleDebug
   ```

### 3. Run the Web App
1. In the same Firebase project, register a **Web app** (`</>`) and copy its `firebaseConfig` values.
2. Create `web/.env.local` from `web/.env.example` and fill in your Firebase keys:
   ```powershell
   Copy-Item web/.env.example web/.env.local
   ```
3. Install dependencies and start the Vite dev server:
   ```powershell
   cd web
   npm install
   npm run dev
   ```
4. Open `http://localhost:5173` in your browser. See [web/README.md](web/README.md) for production build and Firebase Hosting instructions.

---

## Web Keyboard Shortcuts

| Context | Shortcut | Action |
| :--- | :--- | :--- |
| **Study** | `Space` | Flip card |
| **Study** | `→` / `←` | Mark *Know* / *Still learning* |
| **Study** | `H` | Reveal hint |
| **Study** | `S` | Star or unstar card |
| **Study** | `Esc` | Exit study session |
| **Quiz** | `1` – `4` | Select answer choice |
| **Quiz** | `Enter` | Next question |

---

## License

This project is available for educational and classroom use.
