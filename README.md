# Music Practice & Setlist Companion

Android app for musicians: keep a **repertoire** of the songs you play and build ordered **setlists** for your concerts.
Built with Kotlin, Jetpack Compose, Material 3, Room and MVVM.

**Team:** Clara Maaz (Repertoire) · Mia Badran (Setlists)

## Features

### Repertoire (Clara)

- Add, edit and delete songs: title, artist, key, difficulty (1–5) and status. Filter by status, sort by title or difficulty.
- **Key:** a dropdown with the 24 major and minor keys, plus "Unknown".
- **Online song search (iTunes):** type a song name, pick a result, and the app fills in the artist and the duration. The screen shows **Loading**, **Error** and a **Retry** button if there is no internet.
- **Hear the song:** a ▶ / ⏸ button plays the 30-second iTunes preview. A Spotify button opens the song in Spotify.
- **Sheet music:** attach a PDF or a photo to a song and open it later.

### Setlists (Mia)

- Create a setlist, add songs from the repertoire, reorder them with up / down buttons, delete a setlist.
- **Search bar in "Add songs":** type a few letters to find a song quickly by title or artist.
- **Total duration:** the setlist shows its total length, using the song durations from the iTunes search.
- **Venue map:** pick the venue on an OpenStreetMap map (osmdroid, free, no API key). Tap the map to place a marker. The app saves the latitude and longitude with the setlist.
- **Concert reminder:** choose "the day before at 6 PM" or "the morning of the concert at 9 AM" and the phone shows a notification, even if the app is closed. There is also an "in 10 seconds" option to test it during the demo.

Everything is saved in a local Room database, so the data is still there after closing the app.

> Status: total duration (PR #21) and concert reminder (PR #22) are waiting for review. Everything else is on `main`.

## Course requirements

| Requirement | Where we meet it |
|---|---|
| Local database | Room, `data/local/AppDatabase` (version 4, with migrations so no song is lost when the app updates) |
| Web API | iTunes Search API with Retrofit + Gson (`data/remote`), with Loading / Error / Retry states |
| Notifications and background work | WorkManager runs the reminder in the background, a `NotificationChannel` shows it, and the app asks for the notification permission (`reminder/`) |
| Architecture | MVVM: Compose screens → ViewModels with `StateFlow` → repositories → Room DAOs |
| Extra | OpenStreetMap venue map (osmdroid), sheet music attachment, audio preview |

## How to run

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

## Permissions

| Permission | Why |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | iTunes search, song preview and OpenStreetMap tiles |
| `POST_NOTIFICATIONS` | Show the concert reminder. On Android 13+ the app asks the user the first time. |

Sheet music uses the system file picker, so no storage permission is needed.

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

## Similar apps

We compared our app with BandHelper, Set List Maker and OnSong. They are made for bands on stage and most are paid. Ours is free and focuses on one musician: songs filled in from iTunes, automatic set length, a venue map and a concert reminder.
