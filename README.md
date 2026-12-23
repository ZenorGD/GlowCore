# GlowCore

Control Bluetooth LE LED lights (ELK-BLEDOM, BLEDDM, Lotus Lantern style controllers) with a liquid-glass dark interface.

By **Tommy Apps** · package `com.tommyapps.glowcore` · Android 7.0+ · no ads, no tracking, no network access

## Features
- Colour wheel, warm/cool white, RGB fine-tune, favourites, colour from a photo (Eyedropper on Android 17)
- Scenes, controller (hardware) patterns and app-driven animations
- Music sync using the microphone (nothing is recorded or sent anywhere)
- Sleep timer and schedules, home-screen widget, app shortcuts
- Multiple lights, demo mode, rename lights, haptic feedback, shake to toggle

Some controllers cannot report their live state, so changes made with a remote may not appear in the app.

## Build
```
./gradlew assembleRelease
```
The APK is written to `app/build/outputs/apk/release/`. Requires JDK 17+ and the Android SDK (platform 35).

## Feedback
https://docs.google.com/forms/d/e/1FAIpQLSek2T4D1NSp7q77EzwV6RAs8bDVqryGvDw9LV4-wlYMYL09pQ/viewform?usp=publish-editor

## Licence
GPL-3.0-or-later. See [LICENSE](LICENSE).
