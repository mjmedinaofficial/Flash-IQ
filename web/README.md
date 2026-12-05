# Flash IQ for Web

The desktop version of Flash IQ. It uses the **same Firebase project** as the Android app, so accounts, decks, cards, groups and study progress are shared between the two. A card added on the web shows up on the phone instantly, and the other way around.

## 1. One-time setup

### Install Node.js
You already have it (v26). On another computer, install the LTS from <https://nodejs.org>.

### Register a Web app in Firebase
The Android app's `google-services.json` doesn't work in a browser, so the web app needs its own registration:

1. Open <https://console.firebase.google.com> → project **flash-iq** → ⚙ **Project settings**.
2. Under **Your apps**, click **Add app** → **Web** (`</>`), name it `Flash IQ Web`, and click **Register app** (skip Hosting for now).
3. Firebase shows a `firebaseConfig` block. Copy the **`apiKey`** and **`appId`** values.
4. Open `web/.env.local` and paste them in:
   ```
   VITE_FIREBASE_API_KEY=AIza...
   VITE_FIREBASE_APP_ID=1:1092475485838:web:...
   ```
   The other values are already filled in for project `flash-iq`.

`.env.local` is git-ignored, so your keys stay on your machine.

### Install dependencies
```powershell
cd web
npm install
```

## 2. Run it

```powershell
cd web
npm run dev
```

Open <http://localhost:5173>. The first visit shows the welcome tour; after that you land on **Sign In**. Use the same email and password as on the phone.

## 3. Publish it (optional)

Build the static site:
```powershell
npm run build
```
The finished site is in `web/dist`. To put it online with Firebase Hosting:
```powershell
npm install -g firebase-tools
firebase login
firebase init hosting     # public directory: dist · single-page app: Yes · GitHub deploys: No
firebase deploy
```
Then add your Hosting domain under **Authentication → Settings → Authorized domains** (the `*.web.app` domain is usually added automatically).

## 4. Using it

### Students
- **Study (home):** the "Due Today" card, a daily-goal ring, your streak, and all your decks. Pinned decks come first.
- **A deck:** mastery ring, **Review Due Cards**, **Take a Quiz**, study modes (All, Still Learning, Starred, Shuffle), and the term list. Click ☆ to star a card, or 📌 to pin the deck.
- **Studying:** click the card (or press **Space**) to flip it. Drag it right or press **→** for *Know*, and drag left or press **←** for *Still learning*. **S** stars the card, **H** shows the hint, **Esc** closes.
- **Quiz:** press **1–4** to answer and **Enter** for the next question.
- **Settings:** daily goal, Light / Dark / Automatic, accent color, text size.

### Admins (teachers)
- **Decks:** an overview of decks, cards, students and unassigned cards. **New Deck** sets the name, color, icon and an optional due date.
- **A deck:** **Add Card**, **Assign** (pick students or whole groups), **Preview**, **Import** (paste spreadsheet rows or choose a `.csv` file), **Export** (downloads a `.csv`), and **Reorder**. Click a card to edit it, or use 🗑 to delete it.
- **Card form:** front, back, an optional photo, a hint, and who can see the card. **Save & Add Another** lets you type a whole deck quickly. **Duplicate** copies a card; change the deck at the top to move it.
- **Students:** add, rename or delete students, and turn whole decks on or off for each one. The **Groups** tab manages class sections.

## Notes
- **The first account** ever to sign in becomes the admin, the same rule as the Android app.
- **Offline:** the app keeps working offline. Changes sync when you reconnect, and a banner shows while you're offline.
- **Android only:** the home-screen widget and the daily reminder notification exist only on Android.
- **Security rules:** before real students use the app, add Firestore security rules so students can only read their own cards.
