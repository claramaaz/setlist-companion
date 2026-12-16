# Music Practice & Setlist Companion

Android app for musicians: keep a **repertoire** of the songs you play and build ordered **setlists** for your concerts.
Built with Kotlin, Jetpack Compose, Material 3, Room and MVVM.

## 1. Project idea and intended users

Musicians who play concerts (solo artists, band members, music students) usually keep their songs in one place, their setlists in another, and their sheet music somewhere else. This app puts everything together on the phone: you keep the songs you play, fill in their details from an online search, attach the sheet music, and prepare each concert with an ordered setlist, its total duration, its venue and a reminder.

**Intended users:** musicians who prepare and play concerts and want to organize their songs, scores and setlists in one place.

## 2. Team members and contribution summary

| Member | Part | What she built |
|---|---|---|
| **Clara Maaz** | Repertoire | Song list with add, edit, delete, filter and sort. Key dropdown (24 keys). Search bar. Online song search with the iTunes API (Retrofit, Loading / Error / Retry). 30-second audio preview and Spotify link. Sheet music attachment (PDF or photo). App theme and icon. Room migrations 2→3 and 3→4. |
| **Mia Badran** | Setlists | Setlist screens: create, add songs, reorder, delete. Search in "Add songs". Total duration (with unit tests). Venue map (OpenStreetMap). Concert reminder with WorkManager, notification and permission (with unit tests). Edit or remove the date of a setlist. Room migration 1→2. |
| **Both** | Project | Architecture, GitHub issues, one branch per task, pull requests reviewed by the other member, README and presentation. |

## 3. Main features implemented

### Repertoire (Clara)

- Add, edit and delete songs: title, artist, key, difficulty (1–5) and status. Filter by status, sort by title or difficulty.
- **Key:** a dropdown with the 24 major and minor keys, plus "Unknown".
- **Online song search (iTunes):** type a song name, pick a result, and the app fills in the artist and the duration. The screen shows **Loading**, **Error** and a **Retry** button if there is no internet.
- **Hear the song:** a ▶ / ⏸ button plays the 30-second iTunes preview. A Spotify button opens the song in Spotify.
- **Sheet music:** attach a PDF or a photo to a song and open it later. The app keeps a link to the file, not a copy.

### Setlists (Mia)

- Create a setlist, add songs from the repertoire, reorder them with up / down buttons, delete a setlist.
- **Search bar in "Add songs":** type a few letters to find a song quickly by title or artist.
- **Total duration:** the setlist shows its total length, using the song durations from the iTunes search.
- **Venue map:** pick the venue on an OpenStreetMap map (osmdroid, free, no API key). Tap the map to place a marker. The app saves the latitude and longitude with the setlist.
- **Concert reminder:** choose "the day before at 6 PM" or "the morning of the concert at 9 AM" and the phone shows a notification, even if the app is closed. There is also an "in 10 seconds" option to test it during the demo.
- **Edit the date:** change or remove the date of a setlist. If it has a reminder, the reminder moves with the new date.

Everything is saved in a local Room database, so the data is still there after closing the app.

## 4. Technologies and Android concepts used

| Concept | Where we use it |
|---|---|
| Kotlin | The whole app |
| Jetpack Compose + Material 3 | All screens, violet and fuchsia theme |
| Navigation Compose | Bottom bar and routes (`AppNavHost`) |
| MVVM, ViewModel, `StateFlow` | Screen → ViewModel → repository → data source |
| Coroutines and Flow | Database access, API calls, reactive lists |
| Room (with migrations) | Songs, setlists and their order; database version 4 |
| Retrofit + Gson | iTunes Search API, with Loading / Error / Retry states |
| WorkManager | Concert reminder in the background |
| Notifications and permissions | `NotificationChannel`, `POST_NOTIFICATIONS` on Android 13+ |
| Storage Access Framework | Sheet music picker, persistable Uri permission |
| MediaPlayer | 30-second song preview |
| osmdroid (OpenStreetMap) | Venue map |
| Unit tests (JUnit) | Total duration and reminder time calculations |
| Git and GitHub | Issues, short branches, pull requests with review |

### Course requirements

| Requirement | Where we meet it |
|---|---|
| Local database | Room, `data/local/AppDatabase` (version 4, with migrations so no song is lost when the app updates) |
| Web API | iTunes Search API with Retrofit + Gson (`data/remote`), with Loading / Error / Retry states |
| Notifications and background work | WorkManager runs the reminder in the background, a `NotificationChannel` shows it, and the app asks for the notification permission (`reminder/`) |
| Architecture | MVVM: Compose screens → ViewModels with `StateFlow` → repositories → Room DAOs |
| Extra | OpenStreetMap venue map (osmdroid), sheet music attachment, audio preview |

## 5. Setup and run instructions

**Requirements:** Android Studio (latest stable), JDK 17 (bundled with Android Studio), an emulator or an Android phone with Android 8.0 (API 26) or newer.

1. Clone the repository:
   ```
   git clone https://github.com/claramaaz/setlist-companion.git
   ```
2. In Android Studio: **File → Open**, select the `setlist-companion` folder.
3. Wait for the **Gradle sync** to finish.
4. Pick an emulator or a connected phone (USB debugging on) and click **Run ▶**.

No API key is needed. An **internet connection is needed** for the iTunes search, the song preview and the map tiles. The rest of the app works offline.

To check the reminder quickly: open a setlist, tap the bell, allow notifications, and pick "In 10 seconds".

**Tests:** run the unit tests with `./gradlew test` (or right-click the `test` folder → Run). The `androidTest` tests run on a device and uninstall the app afterwards, so use a test emulator, not the one with your real songs.

### Permissions

| Permission | Why |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | iTunes search, song preview and OpenStreetMap tiles |
| `POST_NOTIFICATIONS` | Show the concert reminder. On Android 13+ the app asks the user the first time. |

Sheet music uses the system file picker, so no storage permission is needed.

## 6. Known limitations and future improvements

**Known limitations**

- The in-app preview lasts 30 seconds (iTunes preview). The Spotify button only opens a search in Spotify, it does not play the full song inside the app. Playing full songs would need the Spotify SDK and a Premium account.
- The iTunes search needs an internet connection, and not every song is found. The duration comes from the search result and can differ from your version.
- Sheet music is stored as a link to the file. If the file is moved or deleted, the preview disappears.
- Setlist songs are reordered with up / down buttons, not by drag and drop.
- The reminder offers fixed choices (the day before at 6 PM, the morning of at 9 AM, or in 10 seconds).
- Data is stored only on the phone: no account and no cloud backup.

**Future improvements**

- Practice log: a timer and notes for each song.
- Drag and drop to reorder a setlist, and sharing a setlist as text.
- BPM for each song and a performance mode for the stage.
- Take the sheet music photo directly from the camera.
- Cloud backup of the repertoire and setlists.
- More unit tests for the search repository and the ViewModels.

## Architecture

```
Compose UI → ViewModel (StateFlow) → Repository → DAO → Room (SQLite)
        ↑__________ Room emits a new list through a Flow __________|

Song search:  ViewModel → ItunesRepository → Retrofit (ItunesApi) → itunes.apple.com
Reminder:     ViewModel → ReminderScheduler → WorkManager → ConcertReminderWorker → notification
```

| Folder | Content |
|---|---|
| `data/song` | `SongEntity`, `SongDao`, `SongRepository`, `MusicalKeys` |
| `data/setlist` | `SetlistEntity` (date, venue, latitude/longitude), `SetlistSongCrossRef` (with `position`), `SetlistDao`, repository |
| `data/local` | `AppDatabase` (Room, version 4, migrations 1→2→3→4) |
| `data/remote` | Retrofit client, `ItunesApi`, DTOs, `ItunesRepository` |
| `ui/repertoire` | Song list and edit screens, key dropdown, iTunes search, audio preview, sheet music |
| `ui/setlists` | Setlist screens and ViewModels, song picker with search, total duration, venue map, reminder dialog |
| `reminder` | `ReminderScheduler`, `ConcertReminderWorker`, `ReminderTime` |
| `ui/navigation` | Bottom bar, `AppNavHost`, route `song_edit/{songId}` |
| `ui/theme` | App colors and theme |
| `AppContainer.kt` | Manual dependency injection: creates the database, repositories and Retrofit once |

## How we work

- One GitHub issue and one feature branch off `main` per task (for example `feature/setlist-search`).
- Small, focused commits.
- Every pull request is reviewed by the other teammate before it is merged.
- Only one person changes the database `version` at a time, and always adds a migration.
