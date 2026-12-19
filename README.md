# DeSub — Your subscriptions. Your data. Not Big Tech's.

Every subscription you own, tracked from a screenshot — the price, the currency, the renewal date — without an account, a cloud service, or a company quietly watching what you pay for. DeSub runs entirely on your phone.

Course project for **T120M159 – Technologies for Mobile Devices**, Kaunas University of Technology.

## Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>📸 Smart Scanning</h3>
      <sub>Auto-extract subscription details.</sub>
    </td>
    <td width="50%" valign="top">
      <h3>🌍 Multi-Currency</h3>
      <sub>USD, EUR, GBP, and INR.</sub>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>📊 One Dashboard</h3>
      <sub>Spending insights and 6-month forecasts.</sub>
    </td>
    <td valign="top">
      <h3>🔔 Renewal Reminders</h3>
      <sub>Get notified before renewals.</sub>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>🔄 Self-Healing Dates</h3>
      <sub>Automatically update missed renewals.</sub>
    </td>
    <td valign="top">
      <h3>📱 Home-Screen Widget</h3>
      <sub>Spending and renewals at a glance.</sub>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>📁 CSV Export</h3>
      <sub>Export subscriptions in one tap.</sub>
    </td>
    <td valign="top">
      <h3>📐 Adaptive Layout</h3>
      <sub>Any device, any screen size.</sub>
    </td>
  </tr>
</table>

## Two Journeys Through DeSub

**Add a subscription:**

![Add a subscription flow](docs/flow_add_subscription.png)

**Export your data:**

![Export your data flow](docs/flow_export_data.png)

## Test Screenshots

Try the OCR pipeline yourself with the real mock receipts in `test_screenshots/`:

- `receipt_*.png` — 8 ₹ business receipts 
- `mock_apple_music_eur.png` — EUR receipt (multi-currency, self-healing dates)

```bash
adb push test_screenshots/receipt_HR_Management_System.png /sdcard/Pictures/
```

Then in the app: tap **+** → **Pick Screenshot** → pick the image.

See `diagrams/` for the use case, class, deployment, sequence, state, and OCR-pipeline diagrams.

<details>
<summary><strong>Tech Stack</strong></summary>

| Layer | Technology |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3 |
| OCR / parsing | ML Kit Text Recognition v2, ML Kit Entity Extraction |
| Storage | Room (SQLite) |
| Background work | WorkManager |
| Widget | Jetpack Glance |
| Build | Gradle (Kotlin DSL), KSP |

</details>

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

<details>
<summary><strong>Running Tests</strong></summary>

```bash
./gradlew testDebugUnitTest                 # unit tests
./gradlew connectedDebugAndroidTest          # instrumented tests (needs a connected device/emulator)
```

41 automated tests cover parsing, currency conversion, the Room database, notifications, UI, and widget rendering. See `docs/TEST_CASES.md` for details, including one documented, pre-existing test-isolation flake unrelated to app behavior.

</details>

## Documentation

- `docs/TEST_CASES.md` — test coverage
- `docs/` — real on-device app screenshots (dashboard, OCR fix, self-healing, widget, CSV export)
- `diagrams/` — use case, class, deployment, sequence, state, and OCR-pipeline diagrams

## License

MIT — see [`LICENSE`](LICENSE). The app and its source code may be used for educational purposes.

## Author

Nihar Khera
