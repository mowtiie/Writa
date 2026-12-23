# Writa privacy policy

Last updated: 23 December 2026

Writa is a notes app for Android and Windows. It is open source, so you can check everything below against the [source code](https://github.com/mowtiie/Writa).

## In short

* Writa's developer does not collect, receive or sell your data. There is no Writa server.
* There are no ads, analytics or tracking.
* Your notes are kept on your device. They leave it only if you connect your own [Supabase](https://supabase.com) project, or if you export, share or copy them yourself.

## What is kept on your device

* **Your notes:** titles, text, tags, and the names and descriptions of notebooks. On the device, note titles, text, tags, and notebook names and descriptions are encrypted, with a key protected by Android Keystore or, on Windows, by Windows data protection (DPAPI). Details used to sort and sync them, such as dates and whether a note is pinned or archived, are not encrypted.
* **Your settings,** including the address and public key of your Supabase project if you connected one.
* **Your sign-in,** if you signed in: your email address and the session tokens, stored encrypted. Your password is not stored.

On Android, Writa's data is excluded from Android's cloud backup and device-to-device transfer. Uninstalling the app removes it. On Windows, it is kept in `%LOCALAPPDATA%\Mowtiie\Writa`; delete that folder to remove it.

## Syncing

Syncing is optional and off until you connect a Supabase project that you control, and sign in.

* Writa then sends your email address and password to that project to sign you in, and sends your notes, notebooks and tags to it and fetches them from it, over HTTPS.
* **Notes are not end-to-end encrypted.** Your project stores their titles, text and tags, and notebook names and descriptions, in readable form. Anyone with administrator access to the project can read them.
* Supabase hosts your project and receives the technical information any server does, such as your IP address. Its handling of data is covered by [Supabase's privacy policy](https://supabase.com/privacy).
* If you sign in to a different account on a device, the notes on that device are added to that account.

Signing out, or changing server, leaves your notes on the device.

## Deleting your data

* A note moved to the trash is still kept, on your device and on your server, until you delete it permanently.
* Deleted notebooks and tags are marked as deleted on your server, so your other devices learn of it, and their records stay there.
* To erase everything on the server, delete the data, your account or the whole project in your Supabase dashboard.

## Files, sharing and links

* **Export and backup** write files that are not encrypted, to the place you choose.
* **Share and copy** hand a note's text to the app or clipboard you choose.
* **Import** reads only the files or folders you pick.
* **Links** in a note open only when you choose them. Writa does not load images from the web.

## Crash reports

If the Android app crashes, it saves a report on your device and offers it to you the next time it opens. Nothing is sent unless you choose to email it or save it. A report holds the time, the app version, your device's maker, model and Android version, and where in the code the crash happened. It leaves out error messages, which could quote your notes. Read it before you send it.

If you email a report, the developer receives it along with your email address, and uses them only to fix the problem and reply to you.

## Permissions

The Android app asks only for internet access and the network state, both used for syncing.

## Protecting your screen

Writa has a privacy setting, off by default, that keeps its window out of screenshots and screen recordings.

## Children

Writa is not directed at children and collects nothing about anyone who uses it.

## Changes

Changes to this policy are published in this file, and its history is in the repository.

## Contact

Email [mowtiie.dev@gmail.com](mailto:mowtiie.dev@gmail.com) or [open an issue](https://github.com/mowtiie/Writa/issues).
