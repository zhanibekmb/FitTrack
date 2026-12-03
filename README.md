# FitTrack

Your workouts. Your progress.

FitTrack is an Android workout journal for building routines, recording sets, and following strength progress.

## Screenshots

| Home | Plans | History |
| --- | --- | --- |
| ![Today's workout](docs/screenshots/home-light.png) | ![Workout plans](docs/screenshots/plans-light.png) | ![Workout history and strength chart](docs/screenshots/history-light.png) |

Screenshots are captured from the Android app using example workout records.

## Features

- Home dashboard with today's routine, training days, and statistics from saved results.
- Bottom navigation for Home, Plans, History, and Settings, with each tab retaining its state.
- JSON plan export and import through the Android document picker. Imports create new plan IDs and preserve existing plans.
- Searchable workout plans, day badges, exercise targets, and a floating create button.
- Set-by-set weight and repetition entry, previous results, and additional sets.
- Animated set progress and a circular rest timer with presets, a custom duration, pause, reset, and skip.
- Session cards, expandable set details, and a labeled strength chart for each exercise.
- Exercise library with an adaptive grid, search, muscle filters, pagination, image credits, and retry states.
- Cream and graphite themes with an orange accent, bundled Oswald and Manrope fonts, and a branded adaptive icon.
- System splash screen while saved preferences and workouts load.
- Persistent appearance and workout reminder settings.

## Run

Open the project in Android Studio, sync Gradle, and run `app` on an API 24+ device.
The project uses compile/target SDK 37 and JDK 25 for the Gradle daemon.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --no-configuration-cache --console=plain
```

On Windows, use an ASCII-only `GRADLE_USER_HOME` if the JVM worker cannot start from a path containing Cyrillic characters.

With an emulator or device connected:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest --no-configuration-cache --console=plain
```

`DesignFlowTest` checks navigation, retained search state, and 48dp navigation/FAB targets.
`DesignScreenshotsTest` writes screenshots to the app's external files directory under `screenshots`.
For a compact-device check, run the UI tests at 320dp wide and repeat with a larger system font.

## Data and behavior

The app uses Compose, MVVM, StateFlow, Navigation Compose, Room/KSP, DataStore, Retrofit/Coil, and WorkManager.

Plans, exercise targets, and finished sets are stored in `fittrack.db`. Sample plans are inserted once; deleting all plans keeps the list empty on later launches. API exercises selected for a plan retain their name, muscle group, and equipment locally.

Start a routine from Home or Plans. Enter actual weights and repetitions, then check completed sets. Uncheck a set to correct it. Previous results match the same set number from the latest finished session containing that exercise. Extra sets do not change the plan's targets.

Rest starts after a completed set. Choose 60, 90, or 120 seconds, or enter a custom duration from 1 to 3600 seconds. Back keeps the active workout available through Resume Workout. Finish saves only checked sets in one transaction. Failed saves leave the workout available for retry; repeated Finish actions do not duplicate records.

Deleting a plan keeps its finished sessions. Session names are historical snapshots. Room migrations preserve existing records: v1-to-v2 adds API exercise metadata; v2-to-v3 adds session notes and saved exercise names.

Active workout drafts and the timer survive rotation in the ViewModel. They are cleared after process death; plans and completed results remain in Room. To check a real process restart, install the app and test APKs and run:

```powershell
.\scripts\check-workout-restart.ps1 -Adb 'C:\path\to\AndroidSDK\platform-tools\adb.exe'
```

## Team

- Mukatay Zhanibek: architecture, navigation, and integration.
- Zhangazin Akniyet: exercise catalog and planning.
- Mamyrzhan Sabyrzhan: workout sessions and application design.
- Bakhytzhan Azamat: history and progress.

## Fonts and exercise credits

Oswald and Manrope are bundled under the SIL Open Font License. License texts are included in `app/src/main/assets/licenses/`.
Exercise and image attribution is available through Credits on each catalog card.
