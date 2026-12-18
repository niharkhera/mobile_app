# DeSub — Subscription Tracker

DeSub turns a screenshot of a subscription confirmation (an email, a receipt, an app-store charge notice) into a tracked entry automatically. On-device OCR reads the service name, price, currency, billing cycle, and renewal date, saves it locally, and reminds you a few days before it renews.

No account. No bank connection. No data ever leaves the phone.

Course project for **T120M159 – Technologies for Mobile Devices**, Kaunas University of Technology.

## Key Features

- **Smart receipt scanning** — on-device OCR (ML Kit Text Recognition + Entity Extraction) extracts cost, currency, date, and service name from a screenshot.
- **Multi-currency** — USD, EUR, GBP, and INR, including a regex fallback for ₹/Rs. amounts that ML Kit's entity model does not natively recognize.
- **Unified dashboard** — total spending, a 6-month projection, and a per-subscription breakdown.
- **Renewal reminders** — a daily WorkManager check posts a notification a few days before each subscription renews.
- **Self-healing renewal dates** — a past-due renewal date rolls forward by whole billing cycles automatically.
- **Home-screen widget** — monthly spend, a 6-month trend graph, and upcoming renewals, built with Jetpack Glance.
- **CSV export** — long-press the add button to export all subscriptions via the Android system Save dialog.
- **Adaptive layout** — single-column list on phones, two-column grid on tablets (`WindowSizeClass`).

## Test Screenshots

`test_screenshots/` has the subscription-confirmation mock screenshots used to test the OCR/parsing pipeline — the same kind of image a user picks via "Pick Screenshot":

- `mock_*.png` — the labeled set backing the automated accuracy test (`ScreenshotAccuracyTest`), covering Netflix, Spotify (+ family plan), Amazon Prime, Prime Video, YouTube Premium, Disney+, Hulu, Apple TV, Apple Music (USD and EUR), HBO Max (two variants), iCloud+, Audible, and a few unknown-service/edge-case examples (`bloblo`, `streamnest`, `pulsegrid`, `quillnote`, `notion_plus`, `playstation_plus`). `ground_truth.json` gives the expected name/cost/currency/billing cycle/renewal date for each, used to measure real precision/recall rather than just eyeballing it.
- `receipt_*.png` — 8 real ₹-priced business-subscription receipts (HR Management System, Video Conferencing Pro, Marketing Automation Platform, Design Tool Team License, Data Analytics Suite, Enterprise CRM Suite, Security and Compliance Tool, Cloud Hosting Platform), used to validate the ₹/Rs. OCR fix end-to-end on a real device.

You can test these subscription screenshots on the app yourself: push any of them to your phone and pick them from DeSub's own Add Subscription screen —

```bash
adb push test_screenshots/mock_netflix.png /sdcard/Pictures/
```

then in the app: tap **+** → **Pick Screenshot** → select the image from your gallery. Everything runs through the real on-device OCR pipeline, so you'll see exactly what DeSub extracts (and can compare it against `ground_truth.json`).

See `diagrams/` for the use case, class, deployment, sequence, state, and OCR-pipeline diagrams.

## Tech Stack

| Layer | Technology |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3 |
| OCR / parsing | ML Kit Text Recognition v2, ML Kit Entity Extraction |
| Storage | Room (SQLite) |
| Background work | WorkManager |
| Widget | Jetpack Glance |
| Build | Gradle (Kotlin DSL), KSP |

## Requirements

- Android Studio (current stable)
- An Android device or emulator running Android 8.0 (API 26) or later

## Building From Source

```bash
git clone https://github.com/niharkhera/mobile_app.git
cd mobile_app
./gradlew assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`. Install it with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

A pre-built APK is also attached to the [latest release](../../releases/latest) for anyone who just wants to sideload the app without building it.

## Installing the Pre-Built APK

1. Download `DeSub-debug.apk` from the [Releases](../../releases) page onto your Android device.
2. In **Settings → Apps → Special access**, allow your file manager or browser to install unknown apps (Android will prompt for this the first time you tap the APK).
3. Open the downloaded file and tap **Install**.
4. Open DeSub, tap **+**, and pick a screenshot of a subscription confirmation to try it out.

## Running Tests

```bash
./gradlew testDebugUnitTest                 # unit tests
./gradlew connectedDebugAndroidTest          # instrumented tests (needs a connected device/emulator)
```

41 automated tests cover parsing, currency conversion, the Room database, notifications, UI, and widget rendering. See `docs/TEST_CASES.md` for details, including one documented, pre-existing test-isolation flake unrelated to app behavior.

## Documentation

- `docs/TEST_CASES.md` — test coverage
- `docs/` — real on-device app screenshots: the Dashboard, the empty Add Subscription screen, a ₹ receipt read correctly after the OCR fix, a stale renewal date before/after self-healing, the home-screen widget, and the CSV export flow end to end
- `diagrams/` — use case, class, deployment, sequence, state, and OCR-pipeline diagrams

## License

MIT — see [`LICENSE`](LICENSE). The app and its source code may be used for educational purposes.

## Author

Nihar Khera
