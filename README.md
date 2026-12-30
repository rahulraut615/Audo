# Dual Audio Controller: diagnostics stage

This stage only reports what the phone allows. It does not mix audio or change volumes.

Status: not compiled or tested yet.

## Build in Android Studio
1. Open this folder and let Gradle sync.
2. Debug APK: `./gradlew assembleDebug`, output in `app/build/outputs/apk/debug/`.
3. Release APK: Build > Generate Signed App Bundle / APK, create your own key.

## Build with GitHub Actions
1. Upload the contents of this folder, including `.github`, to a GitHub repository.
2. Open Actions > Build debug APK > Run workflow.
3. Download the `debug-apk` artifact, unzip it and install the APK.

## On the Vivo T3 Pro
1. Start music in Brave, then open the app.
2. Turn on notification access and tap Refresh. Android may first ask you to allow
   restricted settings for a sideloaded app (App info, top-right menu).
3. Tap Copy report and share the text.

SDK 35 and matching library versions are used for this first build. Android Studio can
upgrade them after it compiles once.
