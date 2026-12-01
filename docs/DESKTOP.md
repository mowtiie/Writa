# Writa for Windows

The desktop app has the same notes, tags, Markdown and sync as the Android app, in a window with keyboard shortcuts (Ctrl+/ lists them), a tray icon and an option to start with Windows. It connects to the same Supabase project: set it up as in [SETUP.md](SETUP.md) and sign in with the same account.

## Requirements

* Windows 10 or 11, 64-bit.
* A Supabase project reachable over **HTTPS**, as for the Android app.

## Installing

1. Download `writa-vX.X.msi` from [Releases](https://github.com/mowtiie/Writa/releases), and check it as [VERIFY.md](VERIFY.md) describes.
2. Open the file. Writa installs for your Windows account only, so it needs no admin rights and asks no questions.
3. Open Writa from the Start menu.

The installer isn't signed with a code-signing certificate, so Windows may show **"Windows protected your PC"** the first time. Choose **More info**, then **Run anyway**. The PGP signature in [VERIFY.md](VERIFY.md) is what confirms the file came from me.

## Updating

Download the new `.msi` and open it. It replaces the installed version and keeps your notes and settings. An older version can't be installed over a newer one.

## Uninstalling

If **Start with Windows** is on, turn it off in Writa's Settings first. Then go to **Settings → Apps → Installed apps**, find **Writa** and choose **Uninstall**.

Uninstalling removes the program but not your data, so reinstalling picks up where you left off. To remove that too, delete the data folder below. Your notes in Supabase are not affected either way.

## Where things are

| What | Where |
|---|---|
| The program | `%LOCALAPPDATA%\Writa` |
| Your data: the notes kept on this computer, settings, and your session | `%LOCALAPPDATA%\Mowtiie\Writa` |

The notes and session on this computer are encrypted with keys that Windows protects for your account (DPAPI), so they can't be read from another account or copied to another computer. Moving to a new computer is a fresh sign-in: your notes come back from Supabase.

## Screen readers

Writa works with **NVDA** and **JAWS** through the Java Access Bridge, which Writa turns on for itself. **Narrator** doesn't support Java apps, so it can't read Writa.
