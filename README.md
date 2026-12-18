# Iron Protocol

A personal Android training log for one home-gym lifter: guided lifting sessions, daily 5 km walks, Saturday runs, and body-composition scans — built as an offline-first hybrid WebView app with native Android Health Connect, exact rest-timer alarms, and branded notifications.

## Features

- **7-day AM/PM training plan + hidden Express mode** — 5 lifting days (Back & Core, Legs, Chest/Shoulders & Arms) and 2 mobility/recovery days tailored to a 40 kg plate kit, plus a hidden morning-aware **Express** option (`Short on time?` inside Start Session / Readiness) that strips each day to 2–3 strict primary-focus movements converted to myo-reps (~4–15 min).
- **Plate-realistic progression engine** — exact symmetrical plate ladders for dumbbells, single dumbbell, and barbell across straight sets, myo-reps, pyramids, top sets, supersets, holds, and adjustable warm-ups, with automatic progression, 3-session stall drops, and every-7th-week lighter weeks.
- **Guided session mode** — one-handed dark UI with animated SVG exercise focus cues, coral-orange failure-rep highlights, wall-clock rest/hold timers, audio beeps, and step-by-step state persistence across app exits.
- **Recovery & readiness** — 3-day rolling CNS strain tracker (shifts heavy days automatically at threshold `46`) and daily pre-session readiness check (offers lighter weights when ≤5/9).
- **History, Body & Monthly Report** — pageable 28-day heatmap with inline session editing, per-lift trend charts, body-composition tiles/charts (`1M`/`3M`/`All`), and monthly summaries.
- **Health Connect sync** — writes completed workouts and runs; reads runs, daily walking distance (auto-ticks the 5 km walk), and scale weigh-ins (weight & body fat).
- **Notifications & lock-screen rest timer** — custom two-note chime, lime accent, live lock-screen countdown with `+15s`, session-aware reminders with quick actions (`Start session`, `Log scan`, `Open report`), 10-minute snooze, re-pings, and automatic reboot rescheduling.
- **Optional Gemini AI (BYOK)** — smart-scale screenshot OCR and monthly coaching reviews using your own API key (never exported in backups).
- **Portable JSON backups** — full export/import via Android's document picker (or browser download when run on desktop).

## Architecture

| Path | Role |
| --- | --- |
| `app/src/main/assets/index.html` | Self-contained web app (HTML, CSS, JS) served via `WebViewAssetLoader`. |
| `app/src/main/java/com/ironprotocol/app/MainActivity.kt` | Edge-to-edge `WebView` host, `IronHealth` JS bridge, Health Connect client, SAF file I/O, and back navigation. |
| `app/src/main/java/com/ironprotocol/app/IronAlarms.kt` | `AlarmManager` scheduling for rest timers, `+15s`, reminders, snoozes, and re-pings. |
| `app/src/main/java/com/ironprotocol/app/AlarmReceiver.kt` | Broadcast receivers for alarm triggers and reboot/update/clock rescheduling (`RescheduleReceiver`). |
| `app/src/main/java/com/ironprotocol/app/IronNotifications.kt` | Notification channels, branded builders, countdowns, and reminder actions. |
| `app/src/main/java/com/ironprotocol/app/PermissionsRationaleActivity.kt` | Health Connect permissions rationale UI (Android ≤13 and 14+). |
| `DESIGN.md` & `.impeccable/design.json` | "The Training Log" design system tokens and rules. |
| `CHANGELOG.md` | Chronological log of app changes. |

## Building & Installing

- **CI builds (GitHub Actions):** Pushing to `main` runs `.github/workflows/build-apk.yml` (JDK 17, Gradle 8.11.1) and uploads `app-debug.apk` as an artifact. A fixed `app/debug.keystore` is reused across builds so updates install in place without clearing on-device workout history.
- **Local Android build:**
  ```bash
  gradle assembleDebug
  ```
  Requires JDK 17 and an Android SDK with `compileSdk 36` (`minSdk 26`, `targetSdk 35`).
- **Running in a desktop browser (fallback / emulation):**
  Because the core UI runs purely in the browser (Health Connect and native notification controls hide themselves when `window.IronHealth` is absent), you can serve `app/src/main/assets/` locally over HTTP, log a workout, and export a `.json` backup from **Settings → Export backup**.

## Data & Privacy

- All logs, history, scans, and settings live locally on the device (`localStorage`).
- Health Connect data stays on the phone.
- Network calls only happen when you configure a Gemini API key and explicitly tap **Read screenshot** or **AI review** (sending only that screenshot or monthly stats summary to Google).

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE).

