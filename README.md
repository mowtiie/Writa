<div align="center">

<img src="metadata/en-US/images/icon.png" alt="Writa icon" width="160" height="160">

# Writa

**Your notes. Your server. Your rules.**

Writa is a simple, open-source notes app for Android and Windows that syncs with your own Supabase backend instead of a company's servers. Whether you're using a free Supabase Cloud project or a self-hosted instance, your notes live where you decide.

![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

</div>

## Features

* **Bring your own backend:** any Supabase project, Cloud or self-hosted. Switch servers anytime from Settings, or use Writa without one: your notes stay on the device until you connect.
* **Android and Windows:** the same notes on your phone and your PC. The desktop app opens notes beside the list, and has keyboard shortcuts, a tray icon and an option to start with Windows.
* **Private per account:** each account sees only its own notes, enforced by Row Level Security.
* **Markdown:** a formatting toolbar while you write, and notes that open ready to read, with headings, lists, checklists and quotes.
* **Tables:** pick a size, edit as a grid, add or move rows and columns, paste cells from a spreadsheet, and copy a table as CSV.
* **Code:** fenced code blocks with syntax colouring.
* **Links between notes:** link with `[[Note title]]`, get suggestions as you type, see which notes link back, and keep links working when a note is renamed.
* **Notebooks:** folders for notes, nested as deep as you like, with a tree in the drawer or the rail; rename, move, merge or delete them, and drag them on the desktop. A note is in one notebook.
* **Tags:** label notes, filter the list by tags, open a tag to see its notes, and rename, merge or delete tags. Tags can exist before any note has them.
* **Pin, archive and trash:** keep notes on top, out of the way, or in the trash until you restore them.
* **Select many:** long-press (or Ctrl+click on Windows) to pick several notes and act on them at once.
* **Search and sort:** find notes by title or content, and sort by date or title.
* **Works offline:** notes are kept on the device (encrypted) and sync when you're back online, or when you tap sync. Edits that clash are kept as dated conflict copies.
* **Keyboard friendly:** shortcuts for formatting on Windows and with a hardware keyboard on Android.
* **Markdown in and out:** import files, folders or zips from Joplin, Obsidian, Bear, Notion, Logseq and others, keeping titles, tags, dates and links; export everything as Markdown.
* **Backup:** export your notes to a JSON file and import them back.
* **Make it yours:** light, dark, pure black and dynamic colours, accent colours, serif or sans headings, text size, corners and card styles, and choices for how lists and the editor behave.
* **Privacy:** notes are encrypted on the device, and a privacy mode blocks screenshots. See the [privacy policy](PRIVACY.md).

## Screenshots

<p align="center">
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-1.jpg"><img width="200" alt="Notes list" src="metadata/en-US/images/phoneScreenshots/screenshot-1.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-2.jpg"><img width="200" alt="Reading a note" src="metadata/en-US/images/phoneScreenshots/screenshot-2.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-3.jpg"><img width="200" alt="Writing with the formatting toolbar" src="metadata/en-US/images/phoneScreenshots/screenshot-3.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-4.jpg"><img width="200" alt="Notebooks" src="metadata/en-US/images/phoneScreenshots/screenshot-4.jpg"></a>
</p>

<p align="center">
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-5.jpg"><img width="200" alt="Tags" src="metadata/en-US/images/phoneScreenshots/screenshot-5.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-6.jpg"><img width="200" alt="A note with code" src="metadata/en-US/images/phoneScreenshots/screenshot-6.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-7.jpg"><img width="200" alt="Appearance settings" src="metadata/en-US/images/phoneScreenshots/screenshot-7.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-8.jpg"><img width="200" alt="Dark theme" src="metadata/en-US/images/phoneScreenshots/screenshot-8.jpg"></a>
</p>

<p align="center">
  <a href="metadata/en-US/images/desktopScreenshots/desktop-1.jpg"><img width="410" alt="Writing beside the preview in Split view" src="metadata/en-US/images/desktopScreenshots/desktop-1.jpg"></a>
  <a href="metadata/en-US/images/desktopScreenshots/desktop-2.jpg"><img width="410" alt="Notebooks on Windows" src="metadata/en-US/images/desktopScreenshots/desktop-2.jpg"></a>
</p>

<p align="center">
  <a href="metadata/en-US/images/desktopScreenshots/desktop-3.jpg"><img width="410" alt="The tag dialog" src="metadata/en-US/images/desktopScreenshots/desktop-3.jpg"></a>
  <a href="metadata/en-US/images/desktopScreenshots/desktop-4.jpg"><img width="410" alt="Settings on Windows" src="metadata/en-US/images/desktopScreenshots/desktop-4.jpg"></a>
</p>

## Getting started

You need Android 10 or later, or Windows 10 or 11 (64-bit). Writa works without a server; to sync, you need a Supabase project reachable over HTTPS.

1. Create a Supabase project and run [`schema.sql`](schema.sql) in its SQL Editor.
2. Turn on the **Email** sign-in provider.
3. In Writa, go to **Settings → Connect a server**, enter the project URL and publishable key, then create an account.

**Only use the publishable (or legacy anon) key.** Never paste a secret or `service_role` key into the app: it bypasses Row Level Security.

**Upgrading?** If you sync, run the latest [`schema.sql`](schema.sql) again after a new version adds to it; it is safe to re-run. Writa also offers it when the server is missing something.

See [docs/SETUP.md](docs/SETUP.md) for the full steps and troubleshooting.

## Download

Get the latest release from [Releases](https://github.com/mowtiie/Writa/releases):

* **Android:** the `.apk`.
* **Windows:** `writa-vX.X-setup.exe` (or the `.msi`). [docs/DESKTOP.md](docs/DESKTOP.md) covers installing, updating and where your data is kept.

To check that a download is genuine, see [docs/VERIFY.md](docs/VERIFY.md).

## License

This project is licensed under the GNU General Public License v3.0. See the [LICENSE](LICENSE) file for details.

Icons are [Material Symbols](https://github.com/google/material-design-icons) by Google, licensed under the Apache License 2.0.
