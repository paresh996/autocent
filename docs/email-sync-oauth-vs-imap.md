# IMAP + App Password vs Google OAuth 2.0

Autocent gives you two ways to connect an email account directly: IMAP + App Password and Google OAuth 2.0. You can even keep both connected at the same time for different accounts.

Here is the short answer:

- Pick IMAP + App Password if you only want email tracking, use a non-Gmail provider, or want the fastest setup without touching Google Cloud.
- Pick Google OAuth 2.0 if you use Gmail and also want automated Google Drive backups from the same account.

![Autocent Email Sync screen showing IMAP above Google OAuth 2.0](images/email-guides/compare-01-email-sync-overview.png)

## Side-by-side comparison

| Feature | IMAP + App Password | Google OAuth 2.0 |
| --- | --- | --- |
| Setup effort | Fast (about 2 minutes) | Longer (5 to 10 minutes in Google Cloud Console) |
| Red unverified-app banner | No | Yes, once during sign-in on your own free Client ID |
| Supported email providers | Gmail, Fastmail, iCloud, Yahoo, and custom IMAP | Gmail only |
| Google Drive cloud backups | No | Yes |
| Token expiry | None (until revoked, 2-Step Verification disabled, or password changed) | None while active in In production (expires if unused for 6 months or password changed); 7 days in Testing |
| Direct IMAP IDLE on phone | Yes | No |
| Works without Google Play Services | Yes | Yes (browser PKCE) |
| Self-Hosted Email Bridge | Not needed on phone (Bridge connects via IMAP on your server) | Not needed for mail (keep OAuth only if you want Drive backups) |
| Access scope | Full mailbox login via IMAP (Autocent only reads matching alerts) | Strictly scoped to `gmail.readonly` and `drive.file` |
| Setup guide | [IMAP + App Password guide](imap-app-password-setup.md) | [Google OAuth 2.0 guide](google-oauth-setup.md) |

## Where IMAP + App Password wins

- Faster and simpler setup. You generate a 16-character App Password, paste it into Autocent, and you are done.
- Works with almost any email host, not only Gmail.
- No Google Cloud project, no OAuth consent screen, and no red unverified-app warning banner.
- No token lifetime to manage. Unless you revoke the App Password, change your main password, or turn off 2-Step Verification, it keeps running.
- Unlocks Direct IMAP IDLE on your phone for 1 to 5 second push delivery without any external server.

## Where IMAP + App Password falls short

- Mail only. Google Drive backups strictly require OAuth 2.0 and cannot use an IMAP App Password.
- Technically, an App Password grants IMAP access to the mailbox rather than a read-only API token. Autocent protects it with Android Keystore AES-256-GCM encryption, makes it write-only, excludes it from backups, and only searches matching bank alert senders.
- Some work or school Google Workspace accounts disable App Passwords.

## Where Google OAuth 2.0 wins

- One sign-in covers both Gmail reading and Google Drive automated backups.
- Fine-grained Google permissions: `gmail.readonly` cannot send or delete emails, and `drive.file` can only touch backup files created by Autocent.
- Works even when App Passwords are disabled on a Google Workspace account.
- Uses browser PKCE, so it runs on de-googled Android builds like GrapheneOS and CalyxOS too.

## Where Google OAuth 2.0 falls short

- Longer one-time setup in Google Cloud Console because you create your own free Client ID.
- Shows a red "Google hasn't verified this app" banner once when you sign in, because publishing without paying for Google's restricted-scope verification leaves the project unverified. It is safe to click through since you own the project.
- If you forget to switch Publishing status from Testing to In production, Google expires your login every 7 days.
- Gmail only. It cannot connect to Fastmail, iCloud, or custom IMAP servers.
- Cannot use Direct IMAP IDLE on-device push (use polling, [Email Bridge](email-bridge-setup.md), or [ntfy wake-up](email-ntfy-setup.md) instead).

## Using both at the same time

You do not have to treat this as an either-or choice if you use two accounts.

For example, many people keep Google OAuth 2.0 connected to a primary Gmail account strictly for Google Drive backups, while connecting a separate bank-alert mailbox through IMAP + App Password. Autocent supports both connections concurrently without logging either one out.

## Which one should you pick right now?

1. Do you want Google Drive backups on Gmail? Use [Google OAuth 2.0](google-oauth-setup.md).
2. Do you only want email sync (or local/folder backups)? Use [IMAP + App Password](imap-app-password-setup.md).
3. Do you want near-instant email delivery with minimal phone battery drain? Check the [Self-Hosted Email Bridge guide](email-bridge-setup.md) and the [ntfy wake-up guide](email-ntfy-setup.md).
