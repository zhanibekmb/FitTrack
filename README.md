# FitTrack

Your workouts. Your progress.

FitTrack is an Android workout journal for building routines, recording sets, and following strength progress. Plans and results are stored on the device, the exercise library comes from the public [wger](https://wger.de/) REST API, and a daily WorkManager reminder tells you when today's planned workout is still waiting.

## Screenshots

| Home | Plans | History | Settings |
| --- | --- | --- | --- |
| ![Today's workout](docs/screenshots/home-light.png) | ![Workout plans](docs/screenshots/plans-light.png) | ![Workout history and strength chart](docs/screenshots/history-light.png) | ![Theme and workout reminder settings](docs/screenshots/settings-light.png) |

Workout reminder posted by WorkManager:

![Workout reminder notification](docs/screenshots/reminder-notification.png)

## Main features

- **Home dashboard:** today's routine, the training week, and totals from saved results.
- **Workout plans:** create, edit, search, and delete plans; set a training day and exercise targets.
- **Exercise library:** browse the wger API with search, muscle filters, pagination, images, and credits; add an exercise to a plan.
- **Active workout:** enter real weights and reps set by set, see the previous result, add sets, and use the circular rest timer.
- **History and progress:** session cards with set details, a best-weight chart for each exercise, and total volume.
- **Daily workout reminder (WorkManager):** a notification at a chosen time on days with an unfinished planned workout.
- **Plan backup (files):** export plans to JSON and import them again through the Android file picker.
- **History export (files):** save finished workouts as CSV or share the file with another app.
- **Appearance:** system, light, or dark theme, a bottom navigation bar, a branded icon, and a splash screen.

## Course requirements

| Requirement | Where it is in FitTrack |
| --- | --- |
| MVVM | Compose screens observe `StateFlow` from ViewModels in `ui/*`; ViewModels call repositories in `data/repository`. |
| Navigation | `navigation/FitTrackNavGraph.kt` and `Routes.kt`: bottom tabs, plan details with arguments, workout, exercise progress. |
| API integration | `data/remote` (Retrofit + Gson) and `ExerciseRepository`: wger exercise library with loading, empty, and error states. |
| Room database | `data/local`: plans, planned exercises, finished sessions and sets, cached API exercises; migrations v1→v2→v3. |
| DataStore | `SettingsRepository`: theme mode and reminder on/off and time. |
| Coroutines | Suspend DAO calls, `viewModelScope`, `Dispatchers.IO` for files, `CoroutineWorker` for the reminder. |
| **Advanced feature, Option A: WorkManager** | `reminder/`: daily `PeriodicWorkRequest` running `WorkoutReminderWorker`. |
| **Advanced feature, Option C: File storage** | `data/backup` (JSON plan export/import) and `data/export` (CSV history export and sharing). |

## Architecture

```
Compose screens (ui/*)  ──observe StateFlow──▶  ViewModels (ui/*)
                                                     │
                                                     ▼
                                    Repositories (data/repository)
                    ┌──────────────┬────────────┼──────────────┬──────────────┐
                    ▼              ▼            ▼              ▼              ▼
              Room (data/local) DataStore   Retrofit       Files (SAF)    WorkManager
              fittrack.db       settings    wger API       JSON / CSV     reminder/
```

`FitTrackContainer` creates the shared database and repositories once for the whole app. Screens never touch Room, Retrofit, or files directly.

## Technologies

Kotlin · Jetpack Compose · Material 3 · MVVM · StateFlow · Kotlin Coroutines · Navigation Compose · Room + KSP · Preferences DataStore · Retrofit + Gson + OkHttp · Coil 3 · WorkManager · Storage Access Framework · FileProvider · Core SplashScreen · JUnit, MockWebServer, Compose UI tests.

## Workout reminder (WorkManager)

1. Settings → **Workout reminder** → turn on **Daily reminder**. On Android 13+ the app first asks for the notification permission.
2. Pick the **Reminder time**. The choice is saved in DataStore.
3. `ReminderScheduler` enqueues a unique daily `PeriodicWorkRequest` whose first run is delayed until that time. WorkManager keeps the job after the app is closed and after a reboot. Changing the time replaces the job; turning the reminder off cancels it.
4. When it runs, `WorkoutReminderWorker` reads plans and finished workouts from Room. It notifies only when a plan for today has exercises and has not been finished today, so rest days stay quiet. If the database is busy, it retries up to three times.
5. **Send test reminder** runs the same worker once immediately, so the notification can be shown during a demo.

The rules for times, training days, and pending plans are in `ReminderRules` and are covered by `ReminderRulesTest`.

## File storage

- **Plans → Export Plans / Import Plans:** writes or reads `fittrack_plans.json` through the system file picker. The backup has a schema version, is checked before anything is saved, is limited to 2 MiB, and imports plans with new IDs so existing plans are never overwritten.
- **History → Export CSV / Share CSV:** writes one row per completed set (`date,plan,exercise,set,weight,reps`), with exercise names and correct CSV escaping. Share CSV writes a temporary copy in the app cache and sends it through `FileProvider`.

## Run

Open the project in Android Studio, sync Gradle, and run `app` on an API 24+ device or emulator.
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

## Defense demo

1. **Home:** show today's routine and totals. Turn off the network and open the exercise library to show the error state and Retry.
2. **Plans:** create a plan, add an exercise from the API library, and export the plans to JSON. Import the file to show new copies.
3. **Workout:** start a plan, check a few sets, show the rest timer, rotate the screen, and finish.
4. **History:** show the new session, the chart, and Export CSV / Share CSV.
5. **Settings:** switch the theme, restart the app to show that DataStore kept it, turn on the reminder, and tap **Send test reminder**.
6. **Background work:** close the app and run `adb shell dumpsys jobscheduler | findstr WorkoutReminderWorker` to show the scheduled job.
7. **Git:** show the commit history and pull requests on GitHub.

## Data and behavior

Plans, exercise targets, and finished sets are stored in `fittrack.db`. Sample plans are inserted once; deleting all plans keeps the list empty on later launches. API exercises selected for a plan retain their name, muscle group, and equipment locally.

Start a routine from Home or Plans. Enter actual weights and repetitions, then check completed sets. Uncheck a set to correct it. Previous results match the same set number from the latest finished session containing that exercise. Extra sets do not change the plan's targets.

Rest starts after a completed set. Choose 60, 90, or 120 seconds, or enter a custom duration from 1 to 3600 seconds. Back keeps the active workout available through Resume Workout. Finish saves only checked sets in one transaction. Failed saves leave the workout available for retry; repeated Finish actions do not duplicate records.

Deleting a plan keeps its finished sessions. Session names are historical snapshots. Room migrations preserve existing records: v1-to-v2 adds API exercise metadata; v2-to-v3 adds session notes and saved exercise names.

Active workout drafts and the timer survive rotation in the ViewModel. They are cleared after process death; plans and completed results remain in Room. To check a real process restart, install the app and test APKs and run:

```powershell
.\scripts\check-workout-restart.ps1 -Adb 'C:\path\to\AndroidSDK\platform-tools\adb.exe'
```

## Team and contributions

| Member | Contribution |
| --- | --- |
| **Mukatay Zhanibek** (team lead) | App architecture, `FitTrackContainer`, navigation, settings and DataStore, **WorkManager workout reminder** (`reminder/`, reminder settings, notification permission, test reminder), branch integration and build fixes, README. |
| **Zhangazin Akniyet** | Workout planning screens, wger exercise library (Retrofit, paging, images, error states), **JSON plan export/import** (`data/backup`), Room migration v2→v3. |
| **Mamyrzhan Sabyrzhan** | Active workout session, set editor, rest timer, Room workout persistence, **complete app design**: theme, fonts, icon, splash screen, bottom navigation, redesigned screens, screenshots. |
| **Bakhytzhan Azamat** | Workout history, exercise progress and chart, **CSV history export and sharing** (`data/export`, `FileProvider`). |

## Fonts and exercise credits

Oswald and Manrope are bundled under the SIL Open Font License. License texts are included in `app/src/main/assets/licenses/`.
Exercise and image attribution is available through Credits on each catalog card.
