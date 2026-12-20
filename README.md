# Aster Launcher

[![Android build and emulator checks](https://github.com/Krishnasali/Aster-Launcher/actions/workflows/android.yml/badge.svg)](https://github.com/Krishnasali/Aster-Launcher/actions/workflows/android.yml)

Aster is a native Android home screen for people who want a different set of shortcuts when they sit down to work. Switch from **Everyday** to **Focus** to change the dock and start a 25-minute countdown. Search and customization run on the device.

![Everyday home screen, app drawer, customization and Glacier theme on Android 14](docs/screens.jpg)

[**Download Aster 0.1.0 for Android**](https://github.com/Krishnasali/Aster-Launcher/releases/download/v0.1.0/Aster-0.1.0.apk) · [Emulator test run](https://github.com/Krishnasali/Aster-Launcher/actions/runs/50612351565)

## Try Aster

1. On a phone running Android 8.0 or newer, open the [preview release](https://github.com/Krishnasali/Aster-Launcher/releases/tag/v0.1.0). Download `Aster-0.1.0.apk` under **Assets**.
2. Open the APK to install it. If Android asks for permission to install apps from this source, you can revoke that permission after installation. Keep Play Protect enabled.
3. Open **Aster** from your current launcher. Try searching for an app and opening it.
4. To use Aster every time you go Home, tap the gear, scroll to **Set as home app** and select Aster in Android's chooser.

**Switch back** from the gear under **Change home app**, or search Android Settings for **Home app** and select your original launcher. You can then uninstall Aster normally.

This is a sideloadable preview signed with a temporary CI key. Future builds with a different key require uninstalling this preview first, which clears Aster's preferences. The APK is a launcher for an existing Android installation. It does not change the OS, bootloader, lock screen or system navigation.

## Controls

| Action | How |
| --- | --- |
| Find an app | Swipe up on the portrait home screen or tap **All apps**. Tap **Search apps** for the keyboard. |
| Launch the first result | Press the keyboard search key. Try initials such as `gm` for Google Maps. |
| Customize a dock | Hold an app in the drawer and select a pin or replacement. Hold a pinned icon to reorder or unpin. |
| Change your setup | Use the gear to select Ember, Glacier, Moss or Iris, choose three to five drawer columns or toggle dock labels. |
| Focus | Switch to **Focus** and tap **Start 25 min**. The timer keeps its end time across app restarts. It does not silence apps, block notifications or play an alarm. |

## Scope and privacy

The launcher lists launchable activities for the current Android user. Work profiles, Private Space, third-party widgets and notification badges are outside this preview. The manifest declares a scoped launcher query. There is no internet permission, account, usage-access request or analytics SDK. Dock assignments, appearance and timer state live in local preferences. Search text is not logged.

## Build locally

Use JDK 17, Android SDK platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` or configure the SDK path in Android Studio. The project includes Gradle 8.11.1.

```sh
git clone https://github.com/Krishnasali/Aster-Launcher.git
cd Aster-Launcher
./gradlew testDebugUnitTest assemblePreview
adb install app/build/outputs/apk/preview/app-preview.apk
```

On Windows, use `gradlew.bat`. For ongoing development, use `assembleDebug` for a separate application ID. Keep any permanent signing credentials outside this repository.

## Architecture

| Component | Responsibility |
| --- | --- |
| [Android integration](app/src/main/java/dev/krishnasali/aster/MainActivity.kt) | Home role, package updates, background app discovery and a bounded bitmap cache |
| [Library](app/src/main/java/dev/krishnasali/aster/Library.kt) | Ranked search, dock rules and timer calculations |
| [Home](app/src/main/java/dev/krishnasali/aster/Launcher.kt) | Compose navigation, preferences, clock and focus controls |
| [Panels](app/src/main/java/dev/krishnasali/aster/Panels.kt) | Searchable grid, app actions and customization |
| [Landscape](app/src/main/java/dev/krishnasali/aster/Landscape.kt) | Resolution-independent Canvas artwork drawn from gradients and curves |

The [unit suite](app/src/test/java/dev/krishnasali/aster/LibraryTest.kt) covers ranking, accent handling, dock limits, stale pins and timer bounds. The [device script](ci/device.sh) is for a disposable Android 14 emulator only. It changes the emulator's default home app to exercise the Home key.

Maintained by [Krishna Sali](https://github.com/Krishnasali) · Built with AI assistance.
