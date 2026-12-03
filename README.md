# FitTrack

FitTrack is an Android app that helps users plan workouts, track their exercises and monitor their fitness progress.

We built this application as a university team project. Our goal was to create a simple and convenient workout journal that users can use during their gym sessions.
## Screenshots

| Home | Plans | History | Settings |
| --- | --- | --- | --- |
| ![Home](docs/screenshots/home-new.png) | ![Plans](docs/screenshots/plans-new.png) | ![History](docs/screenshots/history-new.png) | ![Settings](docs/screenshots/settings-new.png) |
## Features

- Create, edit, search and delete workout plans.
- Browse exercises from the wger API.
- Search exercises and filter them by muscle group.
- Track sets, repetitions and weights during workouts.
- Use a rest timer between sets.
- View workout history and progress charts.
- Export and import workout plans using JSON files.
- Export and share workout history as CSV files.
- Receive daily workout reminders.
- Switch between light and dark themes.

## Technologies

| Technology | Purpose |
| --- | --- |
| Kotlin | Main programming language |
| Jetpack Compose | User interface |
| MVVM | Application architecture |
| Navigation Compose | Screen navigation |
| Retrofit | REST API requests |
| Gson | API JSON parsing |
| Coil | Image loading |
| Room | Local database |
| DataStore | Application preferences |
| Coroutines | Asynchronous operations |
| StateFlow | UI state management |
| WorkManager | Workout reminders |
| Storage Access Framework | File import and export |
| JUnit | Unit testing |

## Architecture

The application follows the MVVM architecture.

```text
UI (Jetpack Compose)
        |
    ViewModel
        |
    Repository
        |
   Data Sources
```

The UI displays information and handles user interactions. ViewModels manage the application state, while repositories handle data from the local database, REST API and files.

## Course Requirements

| Requirement | Implementation |
| --- | --- |
| MVVM | ViewModels, repositories and StateFlow |
| Navigation | Navigation Compose |
| REST API | wger exercise catalog |
| Local Database | Room Database |
| Preferences | DataStore |
| Coroutines | Asynchronous data and file operations |
| WorkManager (Option A) | Daily workout reminders |
| File Storage (Option C) | JSON plan backup and CSV history export |

## Advanced Features

### Workout Reminders

Users can enable daily workout reminders and choose their preferred notification time in Settings.

WorkManager checks whether a planned workout has been completed and sends a notification when needed.

![Workout reminder](docs/screenshots/reminder-notification.png)

### JSON Import and Export

Users can export their workout plans as JSON files and save them on their devices. They can also import previously saved plans or share backup files with other users.

Imported plans receive new unique IDs and are saved in Room Database without overwriting existing plans.

### CSV Export

Users can export their completed workouts as CSV files and share their workout history with other applications.

## Getting Started

Requirements:

- Android Studio
- Android device or emulator with API 24 or higher
- JDK 25 for Gradle

Clone the repository:

```bash
git clone https://github.com/zhanibekmb/FitTrack.git
```

Open the project in Android Studio, sync Gradle, select an emulator or Android device and run the app.

## Testing

The project includes unit tests and Android instrumentation tests for the main application features.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Team Members

| Member | Contribution |
| --- | --- |
| Mukatay Zhanibek | Team lead, architecture, navigation, DataStore, WorkManager and project integration |
| Zhangazin Akniyet | Workout plans, REST API integration, exercise catalog, JSON import/export and Room migration |
| Mamyrzhan Sabyrzhan | Workout sessions, set tracking, rest timer, database persistence and application design |
| Bakhytzhan Azamat | Workout history, progress charts, CSV export and sharing |

## Credits

Exercise data and images are provided by the [wger API](https://wger.de/). Exercise attribution is available inside the application.

The application uses Oswald and Manrope fonts under the SIL Open Font License.