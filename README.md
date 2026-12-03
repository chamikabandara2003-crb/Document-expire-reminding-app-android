# Document Expiry Reminder (GWU-HICT-2022-53)

A native Android app (Java, Android Studio) that keeps track of document expiry dates and sends reminders before they expire.

## Features
- Home dashboard with Valid / Expiring Soon / Expired counts and filter tiles
- Add, edit and delete documents (name, category, issue date, expiry date)
- Automatic status: Valid, Expiring Soon (30 days or fewer), Expired
- Document scan: read the issue and expiry dates from a photo (camera or gallery) using on-device text recognition
- Local notifications at 9:00 AM before expiry, even when the phone is locked
- Reminder settings: on/off and 1 / 3 / 7 / 14 / 30 days before expiry, plus a test reminder
- Reminders are set again after the phone restarts
- Local SQLite storage, no account or internet needed

## Technologies
- Java, Android Studio, minimum SDK 26
- SQLite (SQLiteOpenHelper)
- AlarmManager and Notifications
- Google ML Kit text recognition (on-device)
- RecyclerView, Material Components

## Run it
1. Open Android Studio, choose **File > Open** and select this folder.
2. Wait for the Gradle sync to finish.
3. Run the `app` configuration on an emulator or an Android phone.

## Structure (`app/src/main/java/com/example/documentexpiryreminder`)
- `MainActivity`, `DocumentAdapter`: home screen and list
- `FormActivity`: add / edit / delete and document scan
- `SettingsActivity`: reminder settings
- `DbHelper`, `Document`, `Status`, `Utils`: database, model and status logic
- `ReminderScheduler`, `ReminderReceiver`, `BootReceiver`: notifications
- `DateParser`: finds the issue and expiry dates in the scanned text
- 