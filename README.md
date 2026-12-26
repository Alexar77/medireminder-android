# MediReminder

An Android app that keeps track of the medicines you have to take: what, at which meal, from when until when, and whether you took it today. Written in Java for the Mobile Applications course at Harokopio University of Athens.

![The list of active medicines and the add screen](docs/screens.png)

## What it does

- Lists the prescriptions that are active today, ordered by time of day (before breakfast … after dinner)
- Marks a medicine as taken; the mark resets the next day
- Adds and deletes prescriptions, with checks on the dates
- Opens the doctor's address in a maps app
- Exports the active list to the Downloads folder as text or HTML (Android 10 or newer)
- Offers the data to other apps through a `ContentProvider`, with a small test screen in the menu

It does not send notifications.

## Built with

Java 17, Room (SQLite), WorkManager, a `ContentProvider`, RecyclerView and Material Components. Minimum Android version: 6.0 (API 23).

## Run it

Open the folder in Android Studio and press Run, or from a terminal with JDK 17 and the Android SDK:

```bash
./gradlew assembleDebug        # builds app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # runs the tests
```

## Code

| Folder | Contents |
|---|---|
| `data/` | Room entities, queries and database |
| `provider/` | the `ContentProvider` (`content://com.example.medireminder.provider/prescriptions` and `/time_terms`) |
| `worker/` | hourly job that updates which prescriptions are active |
| `ui/` | the screens |
| `export/` | dates, text and HTML export |

## Changes since the coursework version

- The provider was open to every app on the phone, so any app could read or delete the medicines. It now needs a permission that only apps signed with the same key get.
- "Taken" could still show the day after, until the hourly job ran. The list now updates when it opens.
- The date picker opened on the previous day in time zones ahead of UTC, such as Greece.
- "Open Doctor on Map" crashed when no maps app was installed.
- Very large ids sent to the provider could delete a different row, and it accepted invalid dates and meal times that the app could not show.
- The hourly job rewrote whole rows, so it could undo a "Taken" pressed at the same moment. It now changes only its own two fields.
- The meal times are created together with the database, so the first screen always finds them.
- Repaired the Gradle wrapper and added tests.

## Tested

The app builds and 13 tests pass on Robolectric (Android 14, simulated): adding, taking, day change, date picker, export and the provider. Six of them fail on the original code. The picture above comes from the same simulated Android. This version has not been run on a real phone or an emulator.

## Author

Alex Aratos
