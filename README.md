# Nokia Optimizer

Android utility dashboard for Nokia G22 / Android 14. Dark interface, battery/RAM/storage overview, and shortcuts to Android's own management screens.

## Build
Open this project in Android Studio (Gradle 8.9, Android Gradle Plugin 8.7.3, JDK 17), or run:

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions builds the debug APK on every push to `main`. Download it from the Actions run's Artifacts section.

## Important limitations
Without Root or privileged system permissions, Android does not allow ordinary apps to kill arbitrary background processes, clear other apps' private caches, or force hidden system tuning. This app deliberately uses supported Android settings instead of pretending to perform those operations.
