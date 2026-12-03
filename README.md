# Ownly – Product Papers & Warranty Tracker

**Keep every purchase paper, warranty and seller conversation in one place.**

Ownly is an Android app for everything you buy. It stores the invoice, price, serial number and
warranty period for each product, reminds you before a warranty runs out, and — when something
breaks — helps you build a dated complaint record and escalate it.

The app runs entirely on Firebase's free (Spark) plan and is built around a light, brand-first
interface.

---

## ✨ Features

- **Product vault** – Add a product once and keep its invoice, price, serial number and warranty
  period together. Products with a photo show the photo; the rest use the brand placeholder.
- **Invoice scanning** – On-device ML Kit reads the invoice, and only the extracted text is sent to
  Gemini to pull out the product name, brand, price, purchase date, warranty length and serial
  number. Every suggestion is reviewed before it is saved.
- **Warranty reminders** – A daily WorkManager check notifies you before a warranty ends. Choose a
  lead time of 7, 15, 30 or 45 days, or turn reminders off in Settings.
- **Complaint cases** – Open a case against a product and record every call, visit and message on a
  dated timeline. Cases can be resolved and reopened.
- **AI assistance** – Draft a case summary from the timeline, or paste a seller's message and let
  Gemini turn it into a structured timeline entry. Drafts stay drafts until you confirm them.
- **Consumer helpline** – One-tap access to the National Consumer Helpline, its website and WhatsApp,
  plus a short guide to escalating a complaint.
- **Google sign-in** – Email/password or Google through the system account picker.

## 📱 Application Overview

Ownly is built around two objects: **products** and **cases**.

You start by adding a product, either by scanning an invoice or entering the details by hand. Ownly
stores the warranty end date and schedules a reminder for it. If the product later fails, you open a
case against it and log each conversation with the seller. The timeline becomes your evidence, and
the AI tools help you turn it into a clear summary or a written complaint.

Everything is stored per account, so the same user sees the same products and cases on every device
they sign in to.

## 🛠️ Tech Stack

| Area | Choice |
| --- | --- |
| Language / UI | Kotlin, Jetpack Compose (Material 3) |
| Architecture | MVVM, ViewModel + StateFlow, Navigation Compose |
| Authentication | Firebase Auth (email/password and Google via Credential Manager) |
| Database | Cloud Firestore |
| AI | Firebase AI Logic (Gemini), protected by App Check |
| OCR | ML Kit text recognition (on-device) |
| Background work | WorkManager |
| Images | Coil |

The AI layer tries the Flash-Lite models first, races them, and only falls back to the larger Flash
models when the Lite lane is unavailable, so the features stay usable inside the free daily quota.

## 🚀 Getting Started

### Prerequisites

- Android Studio
- JDK 17 or newer
- Android SDK 37
- Git

### Installation

1. Clone the repository:

   ```bash
   git clone https://github.com/Aman-Sharma-267/ownly.git
   cd ownly
   ```

2. Open the project in Android Studio and let Gradle sync.

3. Create a Firebase project with **Authentication**, **Cloud Firestore**, **AI Logic** and
   **App Check** enabled, then add an Android app with the package name `com.ownly.app` and download
   `google-services.json` into the `app/` folder.

   That file is git-ignored on purpose. Without it the app shows a setup screen instead of crashing.

4. Register a debug App Check token: run the app once, copy the token from logcat, and add it under
   **Firebase Console → App Check → Apps → Ownly → Manage debug tokens**.

   The demo token in `app/src/debug/res/values/strings.xml` was revoked after the capstone and will
   not work for you — use your own.

5. Build and install:

   ```bash
   ./gradlew assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## 📂 Project Structure

```text
ownly/
├── app/
│   ├── src/main/java/com/ownly/app/
│   │   ├── data/          models, repositories, auth, AI (Gemini, invoice parser, case summaries)
│   │   ├── reminders/     WorkManager scheduling and notification workers
│   │   └── ui/            screens, shared components, theme, navigation
│   └── src/debug/         debug-only App Check configuration
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 🔒 Security & Privacy

- Firestore data is scoped to the signed-in user; security rules require authentication.
- Only the extracted invoice text is sent to the AI service — invoice photos never leave the device.
- AI suggestions are never saved automatically; the user confirms each one.
- `google-services.json` and `local.properties` are git-ignored and are not part of the repository.
- Firebase App Check limits AI requests to genuine builds of the app.

## 🗺️ Future Enhancements

- Signed release builds and a Play Store listing.
- Offline-first caching for products and cases.
- Hindi and regional-language support.
- Better invoice parsing for multi-page bills and e-invoices.
- Exporting a case timeline as a PDF for consumer-forum submissions.

## 🤝 Contributing

This is a college capstone project, but suggestions and feedback are welcome. Fork the repository,
create a branch, make your changes and open a pull request.

## 👨‍💻 Developer

**Aman Sharma**
GitHub: [@Aman-Sharma-267](https://github.com/Aman-Sharma-267)

## 📄 License

All rights reserved. The Google and WhatsApp marks belong to their respective owners and are used
here only to identify the sign-in and helpline services.
