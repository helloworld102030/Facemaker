# Face Maker

Design your own Galaxy Watch face on your phone, then send it to the watch.

- `mobile/` is the phone editor (Jetpack Compose): live preview, drag to move, colors, fonts, templates.
- `wear/` is the Wear OS watch face. It draws whatever layout the phone sends.
- `shared/` is the model and drawing code used by both, so the preview matches the watch exactly.

## 1. Get the APKs (no Android Studio needed)

1. Create a new GitHub repo and push this folder to it.
2. Open the repo's **Actions** tab, then the **Build APKs** run. If it hasn't started, click **Run workflow**.
3. When it's green (5 to 10 minutes the first time), download the **FaceMaker-APKs** artifact. It contains `mobile-debug.apk` and `wear-debug.apk`.

Or build locally with JDK 17 and the Android SDK: `./gradlew :mobile:assembleDebug :wear:assembleDebug`.

## 2. Install

**Phone:** copy `mobile-debug.apk` over and open it (allow "install unknown apps" when asked).

**Watch** (needs ADB, from Android platform-tools on a computer):

1. On the watch: Settings > About watch > Software information, tap Software version 5 times.
2. Settings > Developer options: turn on ADB debugging and Wireless debugging.
3. If it shows a pairing code: `adb pair <ip>:<pair-port>` and enter the code.
4. `adb connect <ip>:<port>`
5. `adb install wear-debug.apk`

Then long-press your current watch face, scroll to **Face Maker** and select it.

## 3. Use it

Open **Face Maker** on the phone, edit, then press **Send to watch**. The phone and watch need to be paired and connected (Galaxy Wearable app). Both APKs use the same package name and the same signing key (`facemaker.jks`); that is what lets them talk. Don't change either one.

## What's in the editor

Digital time (12/24h, seconds), date (any pattern like `EEE d MMM`), battery % and battery ring, custom text, hour/minute/second hands, tick marks, dots and rings. Per element: size, position, color, font, bold, and whether it shows in always-on mode.

## Not included yet

- Step count and heart rate (need Health Services permissions).
- Complications and tap actions.
- Anti burn-in tweaks beyond hiding elements in always-on mode.

## Known risks

This was written without being able to compile or run it. The first CI run may fail on a small error: paste the log and it'll get fixed. It uses the classic code-based watch face API; Google stopped accepting those on the Play Store in 2026, and I haven't verified sideloaded ones on a Watch 9.

The signing key in this repo is a throwaway for personal sideloading. Don't publish apps with it.
