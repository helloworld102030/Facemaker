# Face Maker

Design a round face on an Android phone and send it to a paired Galaxy Watch9 running One UI 9 Watch (Wear OS 7). The receiver targets Wear OS 6 or newer with Watch Face Push. The editor requires Android 11 or newer and Google Play services.

## Install both apps

1. Open [Build APKs](https://github.com/helloworld102030/Facemaker/actions/workflows/build.yml). Choose a successful build of this version and download **FaceMaker-APKs** while signed in. Extract the ZIP.
2. Install **mobile-debug.apk** on the phone. Open Face Maker.
3. Install **wear-debug.apk** on the paired watch. For wireless ADB, enable developer options by tapping Software version repeatedly in About watch → Software information. Enable ADB debugging and Wireless debugging. On the same network, use Android platform-tools on a computer. The pairing port and connection port are usually different.

   ~~~sh
   adb pair WATCH_IP:PAIRING_PORT
   adb connect WATCH_IP:CONNECTION_PORT
   adb -s WATCH_IP:CONNECTION_PORT install -r wear-debug.apk
   ~~~

   Turn off debugging when finished. Open **Face Maker** in the watch app list once.

4. Pick Digital, Analog or Hybrid on the phone. Tap **Send to watch**. The phone checks the package before queuing it. Wait for **Installed**. The watch app's **Sync** button also checks for the latest transfer.
5. Long-press the current face on the watch and look for **Face Maker** under added faces or Add watch face. Select it once. Later sends update that same entry. The face first appears after a successful transfer.

## Editor

- Tap or drag a visible element. Use the element chips for overlapping hands, tiny dots and hidden items. Size and X/Y sliders work independently.
- Add digital time, date, custom text, battery percentage, battery arc, hour/minute/second hands, tick marks, dots and rings. Text elements have font and weight controls. Try `EEE d MMM`, `yyyy-MM-dd` or `EEEE, MMMM d` for dates. Use ICU date patterns and single quotes for literal words.
- Use the palette or hue slider for elements and the background. Toggle **Always-on preview** to see a dimmer layout on black. Hide the second hand for a quiet always-on face. The system controls refresh frequency and brightness in ambient mode.
- The phone autosaves the current draft. Choosing a template replaces it. Sending an edit replaces the installed design only after successful validation and installation.
- The preview uses the phone's time, locale, fonts and battery. The installed face uses the watch's own values. System fonts and spacing may differ. The picker thumbnail uses a sample time and charge.

## Build and checks

Use JDK 17, Android SDK 36 and the Gradle wrapper.

~~~sh
./gradlew :mobile:testDebugUnitTest :mobile:assembleDebug :wear:assembleDebug
~~~

The project builds two installable apps with the same ID (`com.kai.facemaker`) and signing identity for the Wearable Data Layer. The checked-in key is public and only suitable for development. Use a private signing configuration on **both** apps for distribution. Never upload a production key. Install both apps from the same build.

- `shared/` holds the persisted model, templates, geometry, Canvas preview and Watch Face Format generator. Wear OS renders XML itself. It cannot run the phone's Canvas code as a face.
- `face/` is a resource template compiled by aapt2 during the mobile build. The editor substitutes the design XML and thumbnail, signs with an Android Keystore key, and runs Google's validator. The generated resource package is named `com.kai.facemaker.watchfacepush.design` as required by [Watch Face Push](https://developer.android.com/training/wearables/watch-face-push).
- `wear/` listens for durable Data Layer updates, serializes installation with WorkManager and reports the result to the phone. The platform stores and renders the installed face without a phone connection.
- The JVM test packages and signs each template plus a custom layout, verifies APK signatures and checks the packages using Google's validator. Validate installation, reconnects, ambient behavior and font rendering on a paired watch separately.

If a transfer stays queued, check that both devices are paired, both apps have been opened, and their signatures match. Open the watch app and tap **Sync**. Reinstalling or clearing the phone app can change its local design signing key. If Android rejects a replacement after that, remove the old generated face and send again.
