# Ownly

Ownly keeps the paperwork for everything you buy in one place — invoices, warranty dates and the
conversation trail with a seller — and helps you escalate when something goes wrong.

Built as an Android capstone project with Kotlin and Jetpack Compose, running entirely on Firebase's
free tier.

## What it does

- **Product vault** — add a product once, keep its invoice, price, serial number and warranty period
  together. Products with a photo show the photo; the rest use the brand placeholder.
- **Scan an invoice** — on-device ML Kit reads the invoice, and only the extracted text is sent to
  Gemini to pull out the product name, brand, price, purchase date, warranty length and serial
  number. Every suggestion is shown for review before anything is saved.
- **Warranty reminders** — a daily WorkManager check notifies you before a warranty ends. You choose
  the lead time (7, 15, 30 or 45 days) and can turn reminders off in Settings.
- **Complaint cases** — when a product fails, open a case against it and record every call, visit and
  message on a dated timeline. Cases can be resolved and reopened.
- **AI help with the awkward parts** — draft a case summary from the timeline, or paste a seller's
  message and let Gemini turn it into a timeline entry. Drafts stay drafts until you confirm them.
- **Consumer helpline** — one-tap access to the National Consumer Helpline, its website and WhatsApp,
  plus a short guide to escalating a complaint.

## Tech stack

| Area | Choice |
| --- | --- |
| Language / UI | Kotlin, Jetpack Compose (Material 3) |
| Architecture | MVVM, ViewModel + StateFlow, Navigation Compose |
| Auth | Firebase Auth (email/password and Google via Credential Manager) |
| Data | Cloud Firestore |
| AI | Firebase AI Logic (Gemini), with App Check |
| OCR | ML Kit text recognition (on-device) |
| Background work | WorkManager |
| Images | Coil |

The AI layer tries the Flash-Lite models first, races them, and only falls back to the larger Flash
models when the Lite lane is unavailable, so features stay usable inside the free daily quota.

## Project layout

```
app/src/main/java/com/ownly/app/
├── data/          models, repositories, auth, AI (Gemini, invoice parser, case summaries)
├── reminders/     WorkManager scheduling and notification workers
├── ui/            screens, shared components, theme, navigation
├── MainActivity.kt
└── OwnlyApplication.kt
```

## Running it locally

**Requirements:** Android Studio, JDK 17 or newer, Android SDK 37.

1. Clone the repository.
2. Create a Firebase project with **Authentication**, **Cloud Firestore**, **AI Logic** and **App Check**
   enabled, add an Android app with the package name `com.ownly.app`, and download
   `google-services.json` into `app/`.
   That file is git-ignored on purpose — without it the app shows a setup screen instead of crashing.
3. Register a debug App Check token: run the app once, copy the token from logcat, and add it under
   **Firebase Console → App Check → Apps → Ownly → Manage debug tokens**. The demo token in
   `app/src/debug/res/values/strings.xml` is disabled after the capstone and won't work for you.
4. Build and install:

   ```bash
   ./gradlew assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

The app is light-theme only, in the brand palette (navy `#002444`, teal `#00D5C5`).

## Notes

- Only extracted invoice text leaves the device; invoice photos are never uploaded to the AI service.
- AI suggestions are never saved automatically — you confirm each one.
- This project uses the Spark (free) plan: no Cloud Storage and no paid Cloud Functions.

## Developer

**Aman Sharma**
GitHub: [@Aman-Sharma-267](https://github.com/Aman-Sharma-267)

## License

All rights reserved. The Google and WhatsApp marks belong to their respective owners and are used
here only to identify the sign-in and helpline services.
