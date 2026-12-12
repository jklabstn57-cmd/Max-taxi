# MAX TRACK CALL TAXI & CAB SERVICE — Mobile-First Web App & Installable PWA

**NEXT GENERATION MOBILITY • Dindigul, Tamil Nadu, India**

A standalone, mobile-first React + TypeScript + Vite Progressive Web Application (PWA) for **MAX TRACK CALL TAXI & CAB SERVICE**. It shares the exact Firebase Cloud Firestore backend, named database, collection schema, and Phase 1 operational trial business rules with the MAX TRACK Android Native App without modifying the Android project.

---

## Key Features
- **Mobile-First Futuristic UI:** Deep Midnight Navy (`#030B26` → `#0A2472`), Electric Cyan & Metallic Gold accents, glassmorphism cards, zero horizontal scrolling, bottom navigation bar on phones, adaptive side rail on tablets/desktop.
- **Direct Phase 1 Trial Flow:** Branded MAX TRACK Splash Screen opens straight into the Home Screen (no login, OTP, PIN, or biometric gate in Phase 1). Customer mobile number is collected at booking time.
- **5 Primary Modules:**
  1. **BOOK:** Local, Outstation, and Airport trips, Dindigul presets, date/time, passengers, 4/7/12+ seater fare estimates, validation, and real-time Firestore booking creation.
  2. **MY TRIPS:** Real-time Firestore-synced Upcoming, Active, Completed, and Cancelled trips with driver call, Live Track jump, and printable/shareable invoices.
  3. **LIVE TRACK:** Owner/Manager and Customer views, Dindigul corridor radar plotting real coordinates, explicit `GPS LIVE` vs `GPS UNAVAILABLE` badges, Google Maps handoff, and genuine foreground Browser Geolocation API (with clear notice that continuous locked-screen background tracking requires the MAX TRACK Android Native App).
  4. **CONTACT:** 24x7 Dindigul direct-dial helplines (`0451-2 888 777`, `7094888777`, `7603883344`), WhatsApp instant booking, and Head Office navigation.
  5. **FLEET MANAGEMENT:** 20 initial TN57 vehicles, Dispatch Queue (Assign, Start, Complete & Bill, Cancel), Add/Edit Vehicle & Driver, Compliance/Service reminders, Tariff Manager, Fleet Expansion toggles (`Own: ON`, `Partner: OFF`, `Independent: OFF`), live KPIs, and Share Operational Report.
- **4 User Profiles:** Customer, Driver, Manager, and Owner profiles accessible from the Home Screen Profile Avatar.
- **Live Bilingual UI:** Instant **English ↔ Tamil (தமிழ்)** switching without reload.
- **Installable PWA:** `manifest.webmanifest`, full PNG icon set (`72px`–`512px` + `maskable`), Service Worker (`sw.js`) with offline fallback (`offline.html`) and update banner, plus genuine `beforeinstallprompt` + Chrome Android install instructions.

---

## Shared Firebase Backend Configuration

This web app connects to the existing MAX TRACK Firebase project and named Firestore database:
- **Firebase Project ID:** `gen-lang-client-0172212176`
- **Named Firestore Database ID:** `ai-studio-android-maxtrack-9f29afcc-dc14-4862-af91-07cf632dbfd3`
- **Scoped Phase 1 Trial Workspace:** `trial_workspaces/maxtrack_dgl_phase1_trial_9f29afcc`

### Local Setup
```bash
cd web
cp .env.example .env.local
# Edit .env.local and fill in your Firebase Web App API Key & App ID from Firebase Console -> Project Settings -> Your Apps (Web)
npm install
npm run dev
```

### Build & Automated Tests
```bash
npm run typecheck
npm run build
npm test
```

> **Security Policy:** Never commit `.env`, `.env.local`, `google-services.json`, or Firebase Admin service-account JSON files. Public Firebase Web SDK client identifiers belong strictly in `.env.local` (local) or Vercel Project Environment Variables (production).

---

## Pushing to GitHub
From the `web/` directory (keeping the Web App cleanly separated from Android):
```bash
cd web
git init
git branch -M main
git add .
git commit -m "feat: MAX TRACK mobile-first Web App and installable PWA"
git remote add origin https://github.com/<YOUR_ORG_OR_USER>/<YOUR_REPO_NAME>.git
git push -u origin main
```

---

## Deploying Live to Vercel
1. Import the GitHub repository in **Vercel Dashboard** (`https://vercel.com/new`).
2. If deploying from a monorepo containing both Android and `web/`, set **Root Directory** to `web`. (If pushed from `web/` as its own repo, leave Root Directory empty.)
3. Build settings (automatically picked up from `vercel.json`):
   - **Framework Preset:** Vite
   - **Build Command:** `npm run build`
   - **Output Directory:** `dist`
4. Add **Environment Variables** in Vercel Project Settings:
   - `VITE_FIREBASE_API_KEY`
   - `VITE_FIREBASE_AUTH_DOMAIN` = `gen-lang-client-0172212176.firebaseapp.com`
   - `VITE_FIREBASE_PROJECT_ID` = `gen-lang-client-0172212176`
   - `VITE_FIREBASE_STORAGE_BUCKET` = `gen-lang-client-0172212176.firebasestorage.app`
   - `VITE_FIREBASE_MESSAGING_SENDER_ID` = `426559544663`
   - `VITE_FIREBASE_APP_ID`
   - `VITE_FIRESTORE_DATABASE_ID` = `ai-studio-android-maxtrack-9f29afcc-dc14-4862-af91-07cf632dbfd3`
   - `VITE_MAXTRACK_WORKSPACE_ID` = `maxtrack_dgl_phase1_trial_9f29afcc`
5. Click **Deploy**. Vercel assigns a live HTTPS URL (`https://<your-project>.vercel.app`) required for Service Worker registration and Chrome PWA installation.

---

## Installing MAX TRACK in Chrome on Android
1. Open the deployed HTTPS Vercel URL in **Google Chrome** on an Android phone.
2. Tap the **Install App** button in the MAX TRACK header (when Chrome triggers `beforeinstallprompt`), **or** tap **Chrome menu (⋮) → Install app / Add to Home screen**.
3. Confirm **Install**.
4. Open **MAX TRACK** from the Android home screen — it launches in fullscreen standalone app mode.

---

*Digital Partner: JK LABS TN57 • 9600664552*
