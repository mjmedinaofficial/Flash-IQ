<a id="readme-top"></a>

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner-light.svg" />
  <img alt="Flash IQ — Classroom Flashcards & Spaced Repetition for Android and Web" src="docs/assets/banner-light.svg" width="100%" />
</picture>

<br />

[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-API_24%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![React](https://img.shields.io/badge/React-18-61DAFB?style=for-the-badge&logo=react&logoColor=0B0F19)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6?style=for-the-badge&logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![Vite](https://img.shields.io/badge/Vite-5-646CFF?style=for-the-badge&logo=vite&logoColor=white)](https://vite.dev/)
[![Firebase](https://img.shields.io/badge/Firebase-Auth_%26_Firestore-DD2C00?style=for-the-badge&logo=firebase&logoColor=white)](https://firebase.google.com/)

<p align="center">
  <a href="#overview"><strong>Overview</strong></a> ·
  <a href="#features"><strong>Features</strong></a> ·
  <a href="#spaced-repetition"><strong>Spaced Repetition</strong></a> ·
  <a href="#architecture"><strong>Architecture</strong></a> ·
  <a href="#tech-stack"><strong>Tech Stack</strong></a> ·
  <a href="#getting-started"><strong>Getting Started</strong></a> ·
  <a href="#shortcuts"><strong>Shortcuts</strong></a>
</p>

</div>

---

<a id="overview"></a>

## ✨ Overview

**Flash IQ** is a modern, cross-platform classroom flashcard and spaced-repetition study ecosystem built natively for **Android** (Kotlin & Jetpack Compose) and **Web** (React, TypeScript & Vite), unified by **Firebase Authentication** and **Cloud Firestore**.

Designed around real classroom workflows, teachers curate subject decks, import spreadsheet material, organize students into class sections, and assign cards in a single tap. Students master assigned material across phone and browser through tactile swipe cards, a **5-box Leitner spaced-repetition engine**, auto-generated **multiple-choice quizzes**, **daily goals & streaks**, **scheduled reminders**, and a glanceable **Android home-screen widget**—backed by offline-first caching so study sessions continue seamlessly without an internet connection.

<table>
  <tr>
    <td width="25%" align="center" valign="top">
      <br />
      <strong>📱 + 💻 Cross-Platform</strong>
      <p>Shared accounts, decks, groups, and study progress across Android &amp; Web in real time.</p>
    </td>
    <td width="25%" align="center" valign="top">
      <br />
      <strong>🧠 5-Box Leitner SRS</strong>
      <p>Adaptive review intervals grow from <code>1 day</code> to <code>30 days</code> right before forgetting.</p>
    </td>
    <td width="25%" align="center" valign="top">
      <br />
      <strong>👩‍🏫 Classroom Ready</strong>
      <p>Class groups, granular card assignment, deadlines, student preview, and CSV import/export.</p>
    </td>
    <td width="25%" align="center" valign="top">
      <br />
      <strong>⚡ Offline-First UX</strong>
      <p>Persistent Firestore &amp; local caches, <code>90/120 Hz</code> motion, themes, and custom accents.</p>
    </td>
  </tr>
</table>

---

<a id="features"></a>

## 🚀 Key Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🎓 Student Study Experience</h3>
      <ul>
        <li><strong>Tactile Flashcard Sorting</strong> — Tap (or press <kbd>Space</kbd>) to flip, swipe right for <em>Know</em>, and swipe left for <em>Still learning</em>.</li>
        <li><strong>Multiple-Choice Quizzes</strong> — Auto-generated 4-choice quizzes built dynamically from deck answers that feed directly into SRS mastery.</li>
        <li><strong>Targeted Study Modes</strong> — Filter by <strong>Due Today</strong>, <strong>All Cards</strong>, <strong>Still Learning</strong>, <strong>Starred</strong>, or <strong>Shuffle</strong>, and pin priority decks.</li>
        <li><strong>Daily Goals &amp; Streaks</strong> — Configurable daily targets (<code>10</code>, <code>20</code>, <code>30</code>, or <code>50</code> cards/day) with consecutive-day streak tracking.</li>
        <li><strong>Hints &amp; Visual Cards</strong> — Optional progressive hints and inline card imagery on both study and quiz views.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🏫 Teacher &amp; Admin Studio</h3>
      <ul>
        <li><strong>Curriculum &amp; Deck Builder</strong> — Customize decks with accent colors, icons, descriptions, card ordering, and optional due dates.</li>
        <li><strong>Rapid Card Authoring</strong> — Front/back prompts, optional hints, compressed JPEG photo attachments, duplication, and <em>Save &amp; Add Another</em>.</li>
        <li><strong>Class Sections &amp; Assignment</strong> — Group students into class sections and assign individual cards or entire decks in one tap.</li>
        <li><strong>Spreadsheet &amp; CSV Workflows</strong> — Bulk-import cards by pasting spreadsheet rows or uploading <code>.csv</code> files; export decks to <code>.csv</code> anytime.</li>
        <li><strong>Student Perspective Preview</strong> — Test-drive any deck exactly as students experience it before assigning.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📲 Native Android Integrations</h3>
      <ul>
        <li><strong>Home-Screen Flashcard Widget</strong> — Glanceable <code>AppWidget</code> surfacing an assigned card and today's remaining due count right on the launcher.</li>
        <li><strong>Smart Study Reminders</strong> — Configurable <code>AlarmManager</code> notifications (<em>Morning</em>, <em>Afternoon</em>, <em>Evening</em>, <em>Night</em>) that persist across device reboots.</li>
        <li><strong>High-Refresh-Rate Rendering</strong> — Automatically negotiates <code>90 Hz</code> / <code>120 Hz</code> display modes for fluid pager parallax and card physics.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🎨 Personalization &amp; Resilience</h3>
      <ul>
        <li><strong>Unified Design Language</strong> — Cohesive iOS-inspired interface across Jetpack Compose and React with smooth spring transitions.</li>
        <li><strong>Adaptive Theming</strong> — <em>Automatic</em>, <em>Light</em>, and <em>Dark</em> appearance modes, selectable accent palettes, and 4 text-size scales.</li>
        <li><strong>Offline Continuity</strong> — Live connectivity banner plus local caching (<code>SharedPreferences</code> + Firestore offline cache / <code>IndexedDB</code>).</li>
      </ul>
    </td>
  </tr>
</table>

---

<a id="spaced-repetition"></a>

## 🧠 Leitner Spaced Repetition

Every study swipe and quiz answer updates the student's per-card **Leitner Box** (`0–5`), scheduling reviews right before memory decay while keeping daily workloads manageable:

```mermaid
flowchart LR
    New["🃏 Box 0 · Today"] -->|"Know ✓"| B1["📦 Box 1 · 1d"]
    B1 -->|"Know ✓"| B2["📦 Box 2 · 3d"]
    B2 -->|"Know ✓"| B3["📦 Box 3 · 7d"]
    B3 -->|"Know ✓"| B4["📦 Box 4 · 14d"]
    B4 -->|"Know ✓"| B5["🏆 Box 5 · 30d"]

    B1 & B2 & B3 & B4 & B5 -.->|"Still Learning ✗"| New
```

| Stage | Leitner Box | Next Review Interval | Trigger |
| :--- | :---: | :---: | :--- |
| **Learning / Reset** | `Box 0` | **Same day** (`+0d`) | New card or marked *Still learning* / missed in quiz |
| **Short-Term** | `Box 1` | **1 day** (`+1d`) | 1st consecutive *Know* / correct answer |
| **Reinforcing** | `Box 2` | **3 days** (`+3d`) | 2nd consecutive *Know* / correct answer |
| **Consolidating** | `Box 3` | **7 days** (`+7d`) | 3rd consecutive *Know* / correct answer |
| **Long-Term** | `Box 4` | **14 days** (`+14d`) | 4th consecutive *Know* / correct answer |
| **Mastered** | `Box 5` | **30 days** (`+30d`) | 5th+ consecutive *Know* / correct answer |

---

<a id="architecture"></a>

## 🏗️ Architecture & Real-Time Sync

Both clients follow a reactive unidirectional data flow against a shared **Firebase** project, combining instant local reads with cloud conflict resolution (`updatedAt` last-write-wins sync on student progress):

```mermaid
flowchart TB
    subgraph Clients["Client Applications"]
        direction LR
        subgraph AndroidApp["📱 Android App (Kotlin + Jetpack Compose)"]
            ComposeUI["Compose Screens & Theme"]
            VM["ViewModels & Repositories"]
            LocalPrefs["SharedPreferences & StudyCache"]
            Widget["Home-Screen Widget & Reminders"]
            ComposeUI --> VM
            VM <--> LocalPrefs
            LocalPrefs --> Widget
        end

        subgraph WebApp["💻 Web App (React + TypeScript + Vite)"]
            ReactUI["React Pages & UI Kit"]
            Store["Reactive Store & SRS Engine"]
            IDB["localStorage & IndexedDB Cache"]
            ReactUI --> Store
            Store <--> IDB
        end
    end

    subgraph Firebase["☁️ Firebase Backend"]
        Auth["Firebase Authentication (Email / Password)"]
        Firestore[("Cloud Firestore (users · subjects · flashcards · groups · progress)")]
    end

    VM <-->|"Real-time Listeners"| Firestore
    Store <-->|"Real-time Listeners"| Firestore
    VM <--> Auth
    Store <--> Auth
```

<details>
<summary><strong>📂 View Cloud Firestore Collections &amp; Data Schema</strong></summary>
<br />

| Collection | Document Key | Core Fields | Purpose |
| :--- | :--- | :--- | :--- |
| `users` | `{uid}` | `username`, `displayName`, `email`, `role` (`ADMIN` \| `STUDENT`), `createdAt` | User profile & role-based access control |
| `subjects` | `{subjectId}` | `title`, `description`, `color`, `icon`, `dueDate`, `createdAt` | Subject decks, visual styling & optional deadlines |
| `flashcards` | `{cardId}` | `subjectId`, `question`, `answer`, `hint`, `imageData`, `assignedUserIds`, `order` | Individual flashcards, media & student assignments |
| `groups` | `{groupId}` | `name`, `memberIds`, `createdAt` | Classroom sections for batch deck assignment |
| `progress` | `{uid}` | `json` (`known`, `starred`, `pinned`, `days`, `srs`, `goal`, `todayCount`), `updatedAt` | Cross-device Leitner SRS state, streaks & daily goals |

</details>

---

<a id="tech-stack"></a>

## 🛠️ Tech Stack & Platform Matrix

### Core Technologies

| Layer | Stack | Highlights |
| :--- | :--- | :--- |
| **Android Client** | ![Kotlin](https://img.shields.io/badge/Kotlin_2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white) ![Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white) ![Gradle](https://img.shields.io/badge/AGP_9.5-02303A?style=flat-square&logo=gradle&logoColor=white) | Compose BOM `2026.02`, Navigation Compose, ViewModel + Coroutines/Flow, `RemoteViews` Widget, `AlarmManager` (Min SDK `24` · Target SDK `37`) |
| **Web Client** | ![React](https://img.shields.io/badge/React_18-20232A?style=flat-square&logo=react&logoColor=61DAFB) ![TypeScript](https://img.shields.io/badge/TypeScript_5.6-3178C6?style=flat-square&logo=typescript&logoColor=white) ![Vite](https://img.shields.io/badge/Vite_5-646CFF?style=flat-square&logo=vite&logoColor=white) ![React Router](https://img.shields.io/badge/React_Router_6-CA4245?style=flat-square&logo=reactrouter&logoColor=white) | Responsive SPA, keyboard-first study/quiz controls, Lucide icons, zero-runtime CSS custom properties |
| **Cloud & Auth** | ![Firebase](https://img.shields.io/badge/Firebase_Auth-DD2C00?style=flat-square&logo=firebase&logoColor=white) ![Firestore](https://img.shields.io/badge/Cloud_Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black) | Email/Password authentication, real-time snapshot listeners, multi-tab IndexedDB & mobile offline persistence |

### Platform Capabilities

| Capability | 📱 Android (`app/`) | 💻 Web (`web/`) |
| :--- | :---: | :---: |
| Email/Password Auth & Role Routing (`ADMIN` / `STUDENT`) | ✅ | ✅ |
| Deck Creation, Card Images, Hints & Student Preview | ✅ | ✅ |
| Class Groups & CSV Import / Export | ✅ | ✅ |
| Swipe Flashcards, Leitner 5-Box SRS & Multiple-Choice Quiz | ✅ | ✅ |
| Daily Study Goals, Streaks & Offline Mode | ✅ | ✅ |
| Light / Dark / Automatic Theme, Accent Colors & Text Scaling | ✅ | ✅ |
| Home-Screen Flashcard Widget & Scheduled Daily Notifications | ✅ | — |
| Full Keyboard-First Study & Quiz Shortcuts | — | ✅ |

---

## 📁 Project Structure

```text
Flash-IQ/
├── app/                                       # Native Android application (Kotlin + Jetpack Compose)
│   └── src/main/
│       ├── java/com/example/prelimproject/
│       │   ├── models/                        # Domain models, Firestore repositories & SRS/Group ViewModels
│       │   ├── navigation/                    # Compose NavHost, transitions & Firebase setup guard
│       │   ├── platform/                      # Home-screen AppWidget, AlarmManager reminders & connectivity
│       │   ├── screens/                       # Onboarding, Auth, Student, Admin, Study, Quiz & Settings UI
│       │   └── ui/                            # Adaptive theme tokens, typography & reusable components
│       └── res/                               # Launcher icons, widget RemoteViews layouts & XML resources
├── web/                                       # Companion Web application (React + TypeScript + Vite)
│   ├── public/                                # Vector app mark (favicon.svg) & static assets
│   ├── src/
│   │   ├── data/                              # Firestore real-time store & synced Leitner SRS engine
│   │   ├── pages/                             # Auth, Onboarding, Settings, Student & Admin routes
│   │   └── ui/                                # Shared UI component kit & animated backgrounds
│   └── README.md                              # Web-specific setup & Firebase Hosting deployment guide
├── docs/assets/                               # Light/Dark adaptive SVG README banners
├── build.gradle.kts                           # Root Gradle build configuration
└── gradle/libs.versions.toml                  # Centralized Gradle dependency catalog
```

---

<a id="getting-started"></a>

## ⚡ Getting Started

> [!TIP]
> **Graceful Setup Guard:** Both the Android and Web apps build and launch cleanly even before Firebase credentials are added—displaying an interactive in-app setup checklist until connected.

### 1. Create & Configure Firebase
1. Create a new project in the [Firebase Console](https://console.firebase.google.com/).
2. Navigate to **Build → Authentication → Sign-in method** and enable **Email/Password**.
3. Navigate to **Build → Firestore Database** and create a database instance.

> [!IMPORTANT]
> **Automatic Admin Bootstrap:** The **very first account** to sign up against an empty `users` collection is automatically assigned the `ADMIN` (teacher) role. All subsequent sign-ups default to `STUDENT`.

### 2. Run the Android App (`app/`)
1. In Firebase Console → **Project settings → Your apps**, add an **Android app** with package name:
   ```text
   com.example.prelimproject
   ```
2. Download `google-services.json` and place it in `app/google-services.json` *(git-ignored)*.
3. Open the project root in **Android Studio** and run the `app` configuration on an emulator or physical device (**Android 7.0 / API 24+**), or assemble from the CLI:
   ```powershell
   .\gradlew assembleDebug
   ```

### 3. Run the Web App (`web/`)
1. Prerequisite: **Node.js 20+** ([nodejs.org](https://nodejs.org/)).
2. In the same Firebase project, add a **Web app** (`</>`) and copy its `firebaseConfig` credentials.
3. Copy the environment template to `web/.env.local` *(git-ignored)* and populate your keys:
   ```powershell
   Copy-Item web/.env.example web/.env.local
   ```
   ```ini
   VITE_FIREBASE_API_KEY=your_api_key
   VITE_FIREBASE_AUTH_DOMAIN=your_project.firebaseapp.com
   VITE_FIREBASE_PROJECT_ID=your_project
   VITE_FIREBASE_STORAGE_BUCKET=your_project.firebasestorage.app
   VITE_FIREBASE_MESSAGING_SENDER_ID=your_sender_id
   VITE_FIREBASE_APP_ID=your_web_app_id
   ```
4. Install packages and launch the development server:
   ```powershell
   cd web
   npm install
   npm run dev
   ```
5. Open [http://localhost:5173](http://localhost:5173). For production builds and **Firebase Hosting** deployment, see [web/README.md](web/README.md).

---

<a id="shortcuts"></a>

## ⌨️ Keyboard Shortcuts (Web)

| Mode | Key | Action |
| :--- | :---: | :--- |
| **Study Session** | <kbd>Space</kbd> | Flip current flashcard |
| **Study Session** | <kbd>→</kbd> | Mark card as **Know** (advance Leitner box) |
| **Study Session** | <kbd>←</kbd> | Mark card as **Still learning** (reset to Box 0) |
| **Study Session** | <kbd>H</kbd> | Reveal card hint |
| **Study Session** | <kbd>S</kbd> | Star or unstar current card |
| **Study Session** | <kbd>Esc</kbd> | Exit study session |
| **Multiple-Choice Quiz** | <kbd>1</kbd> <kbd>2</kbd> <kbd>3</kbd> <kbd>4</kbd> | Select answer option |
| **Multiple-Choice Quiz** | <kbd>Enter</kbd> | Advance to next question |

---

<div align="center">

<img src="web/public/favicon.svg" width="38" height="38" alt="Flash IQ Icon" />

**Flash IQ** · Built by [@mjmedinaofficial](https://github.com/mjmedinaofficial)

<sub>Available for educational and classroom use · <a href="#readme-top">Back to top ↑</a></sub>

</div>
