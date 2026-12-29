# Nexo 2.0

Nexo is a local-first Android app for notes, reminders, troubleshooting and planning. It works without an account or an internet connection.

[![Download APK](https://img.shields.io/badge/Download-Nexo%202.0-000000?style=for-the-badge&logo=android&logoColor=white)](https://github.com/shaikr34-boop/Nexo/releases/tag/v2.0)

**[Browse releases](../../releases)** · Android 8.0 or newer · Java · Native Android Views

## A day with Nexo

- **Notes** — Pin a packing list and keep a photo with it.
- **When** — Get a reminder to back up photos when Wi-Fi connects. Choose Off, Saver or Live for background checks.
- **Fixes** — Save the steps that got your headphones working and track whether they work again.
- **Plans** — Link a photo walk to an editing session and preview how a delay affects the rest of the day.

Today brings plans, active reminders and pinned notes together. Search across all four sections. Switch between Paper White and OLED Black and adjust animations and touch feedback.

## Preview

### Two themes. One experience.

| OLED Black | Paper White |
|:---:|:---:|
| <img src="previews/OLED-Today.png" width="320"> | <img src="previews/Paper-Today.png" width="320"> |

### Explore Nexo

| Notes | When | Plans |
|:---:|:---:|:---:|
| ![](previews/OLED-Notes.png) | ![](previews/Paper-When.png) | ![](previews/Paper-Plans.png) |

| Fixes | Privacy Lock |
|:---:|:---:|
| <img src="previews/Paper-Fixes.png" width="280"> | <img src="previews/OLED-Lock.png" width="280"> |

*UI previews recreated using Nexo's original artwork and sample data.*

## Try a reminder

Open **Quick reminder** and type “Check laundry in 20 minutes” or “Call home tomorrow at 9 am”. Review the date and time. To receive an alert while away, select **Alert me even when Nexo is closed** and allow notifications. Otherwise the app checks while open and when you return.

For recurring Wi-Fi alerts, choose **When → Live** and allow background checks for that rule. Saver checks periodically and can miss short connections. Android battery settings and alarm access can affect timing. Use **When → Delivery checks & test alerts** to troubleshoot.

## Privacy

- No account, analytics SDK or Android INTERNET permission. Network state access lets Nexo detect Wi-Fi connections.
- Records are encrypted in app-private storage. A separate encrypted schedule supports background checks. Android device authentication protects the interface. Background processing can run without opening the vault screen.
- Notifications use generic text. The widget contains shortcuts only. Nexo requests screenshot blocking.
- Calendar import is optional. Encrypted backup export is manual. The selected file provider determines where the export goes. Keep your password safe.
- Clearing app data or uninstalling removes the local vault. Export an encrypted backup first.

## Build and test

Open this folder in Android Studio with JDK 17, Android SDK 35 and Gradle 8.9. This project uses Android Gradle Plugin 8.7.3. Use a local Gradle installation if prompted. No signing keys or Gradle wrapper are included. For a local debug build, run `gradle :app:assembleDebug`.

For the standalone Java checks, set ECJ_JAR to the Eclipse compiler JAR and run `bash tests/run.sh`. The v2.0 host suite passed 9,584 checks. These cover logic including parsing, scheduling and linked plans. Device-specific notification delivery, battery consumption and sustained high-refresh performance still need real-device testing.

## Feedback

Open an issue with your phone model, Android version, expected behavior and steps to reproduce using sample data. Never post personal notes, backups, passwords or signing keys.
