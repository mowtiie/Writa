# Setting up your Supabase project

Writa works on its own, with your notes kept on the device. To sync them between your phone and your PC, it uses your own Supabase project. Setting one up takes a few minutes.

## Requirements

* Android 10 (API 29) or later, or Windows 10 or 11 (64-bit) for the [desktop app](DESKTOP.md).
* A Supabase project reachable over **HTTPS**: a free [Supabase Cloud](https://supabase.com) project or your own self-hosted instance.

## Steps

1. Create a project at [supabase.com](https://supabase.com), or run your own.
2. In the **SQL Editor**, run [`schema.sql`](../schema.sql). It creates the `notes`, `notebooks` and `tags` tables, their Row Level Security policies and the edit-time triggers. The script is safe to run again.
3. Under **Authentication → Sign In / Providers**, enable **Email**. For the easiest setup, turn off **Confirm email**. Otherwise new users must confirm by email first, which needs working email delivery.
4. Copy your **Project URL** and **publishable key** from the project's **Connect** dialog (or **Settings → API Keys**). Legacy `anon` keys still work but Supabase is phasing them out, so prefer the publishable key (`sb_publishable_...`).
5. In Writa, go to **Settings → Connect a server**, enter the URL and key, and create an account. Notes you wrote before connecting are added to your account.

**Only use the publishable (or legacy anon) key.** Never paste a secret or `service_role` key into the app: it bypasses Row Level Security.

## Changing server

Go to **Settings → Change server**, or tap **Change server** on the sign-in screen.

## Troubleshooting

**"Could not reach that server"**: check the URL. It must start with `https://`, for example `https://yourproject.supabase.co`.

**"Couldn't make a secure connection"**: the server's HTTPS certificate isn't trusted by your phone or PC. This is common with self-hosted servers that use a self-signed certificate.

**"The server rejected this key"**: you entered the wrong key. Use the publishable (or anon) key, not a secret key.

**"The server answered with HTTP …"**: the URL points at something that isn't a Supabase project. Check that it's the Project URL, without any extra path.

**"Update your database"**: the database is missing parts of the Writa setup, either because `schema.sql` was never run or because a newer version of Writa needs more. Tap **Copy SQL**, run it in the SQL Editor, then tap **Check again**.

**"Check your email to confirm your account"**: **Confirm email** is on in Supabase. Open the link in the email, then sign in, or turn the setting off (step 3).

**Can't create an account at all**: check that the **Email** provider is enabled (step 3).
