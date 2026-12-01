<div align="center">

<img src="metadata/en-US/images/icon.png" alt="Writa icon" width="160" height="160">

# Writa

**Your notes. Your server. Your rules.**

Writa is a simple, open-source notes app that connects to your own Supabase backend instead of a company's servers. Whether you're using a free Supabase Cloud project or a self-hosted instance, your notes live where you decide.

![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

</div>

## Features

* **Bring your own backend:** any Supabase project, Cloud or self-hosted. Switch servers anytime from Settings.
* **Private per account:** each account sees only its own notes, enforced by Row Level Security.
* **Markdown:** a format toolbar while you write, and a preview with headings, lists and checklists.
* **Tags:** label notes, open a tag to see its notes, and rename, merge or delete tags.
* **Pin, archive and trash:** keep notes on top, out of the way, or in the trash until you restore them.
* **Select many:** long-press to pick several notes and act on them at once.
* **Search and sort:** find notes by title or content, and sort by date or title.
* **Works offline:** notes are kept on the device (encrypted) and sync when you're back online. Edits that clash are kept as conflict copies.
* **Backup:** export your notes to a JSON file and import them back.
* **Themes and privacy:** light, dark and dynamic colors, plus a privacy mode that blocks screenshots.

## Screenshots

<div align="center">
  <img src="metadata/en-US/images/phoneScreenshots/screenshot-1.png" alt="Notes list" width="30%" />
  <img src="metadata/en-US/images/phoneScreenshots/screenshot-2.png" alt="Note preview with Markdown" width="30%" />
  <img src="metadata/en-US/images/phoneScreenshots/screenshot-3.png" alt="Settings in dark theme" width="30%" />
</div>

## Getting started

You need Android 10 or later and a Supabase project reachable over HTTPS.

1. Create a Supabase project and run [`schema.sql`](schema.sql) in its SQL Editor.
2. Turn on the **Email** sign-in provider.
3. Enter the project URL and publishable key in Writa, then create an account.

**Only use the publishable (or legacy anon) key.** Never paste a secret or `service_role` key into the app: it bypasses Row Level Security.

See [docs/SETUP.md](docs/SETUP.md) for the full steps and troubleshooting.

## Download

Get the latest APK from [Releases](https://github.com/mowtiie/Writa/releases). To check that a download is genuine, see [docs/VERIFY.md](docs/VERIFY.md).

On Windows, get the `.msi` from the same page: [docs/DESKTOP.md](docs/DESKTOP.md) covers installing, updating and where your data is kept.

## License

This project is licensed under the GNU General Public License v3.0. See the [LICENSE](LICENSE) file for details.
