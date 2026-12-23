# Set up Google OAuth 2.0 with your own Client ID

Google OAuth 2.0 lets one Gmail sign-in power both read-only bank email sync and Google Drive cloud backups inside Autocent.

Because Autocent is free and open source with no paid developer backend or Google verification subscription, it does not ship a shared commercial Client ID that works for every user. Instead, you create your own free Client ID in Google Cloud Console and paste it into the app. It takes about 5 to 10 minutes once.

If you do not need Google Drive backups, [IMAP with an App Password](imap-app-password-setup.md) is quicker to set up and skips Google Cloud altogether. For a side-by-side breakdown, read [IMAP vs Google OAuth 2.0](email-sync-oauth-vs-imap.md).

## Why you will see a red warning banner

When you publish your own OAuth app in Google Cloud Console without paying for a formal security audit (which Google requires for restricted scopes like Gmail), Google shows a red warning screen that says "Google hasn't verified this app" the first time you sign in.

That warning is expected and safe to click past here because:

- You are the developer who created that Client ID in your own Google Cloud project.
- Your Client ID stays private to your own setup, and even if someone else saw it, it can never grant access to your Google account without your login and consent.
- Your tokens go straight between Google and Autocent on your phone. Autocent has no server sitting in the middle.

Publishing the app to "In production" without paying for verification keeps it free for personal use (Google allows up to 100 unverified users on your own project) and stops your login from expiring every 7 days.

## Step 1: Gather your app details from Autocent

Before opening Google Cloud Console, copy two values directly from Autocent:

1. Open Autocent, go to Settings -> SMS & Email Tracking, turn on Email Tracking (if you plan to sync Gmail), and tap Email Sync.
2. Scroll to the Google OAuth 2.0 card.
3. Expand App details for Google Cloud Console.
4. Keep this screen handy or copy both values into a note:
   - Package name (usually `dev.autocent` for release builds, or `dev.autocent.debug` for debug builds).
   - SHA-1 certificate fingerprint (calculated automatically from your installed APK).

If you ever switch from a debug build to a release build (or from a self-built APK to an official signed release), the package name or SHA-1 can change. You can add another Android OAuth client inside the same Google Cloud project if needed.

## Step 2: Create a free Google Cloud project

1. Open [console.cloud.google.com](https://console.cloud.google.com) on a computer (easier than mobile) and sign in with your Google account.
2. Click the project selector near the top-left corner of the toolbar.
3. Click New Project.
4. Name it something recognizable, like `Autocent Personal`.
5. Click Create, then wait a few seconds and select that new project from the project selector.

No billing account or credit card is required.

## Step 3: Enable the Gmail API and Google Drive API

1. Open the left menu and go to APIs & Services, then Library.
2. Search for `Gmail API`, open it, and click Enable.
3. Go back to Library, search for `Google Drive API`, open it, and click Enable.

If you only want Google Drive backups (and use IMAP or Email Bridge for bank emails), you only need to enable `Google Drive API`.

## Step 4: Configure the OAuth consent screen

Google Cloud shows this under Google Auth platform (newer layout) or APIs & Services -> OAuth consent screen (classic layout). The fields are the same.

1. Choose Get Started (or pick External as the user type).
2. Enter an app name like `Autocent Personal` and select your email as the user support email.
3. Under Audience / User Type, choose External (required for personal `@gmail.com` accounts).
4. Enter your email under Developer contact information and finish saving.

### Add the required scopes

1. Open Data Access (or Scopes on the classic layout) and click Add or Remove Scopes.
2. Add these two scopes:
   - `https://www.googleapis.com/auth/drive.file` (lets Autocent read and write only backup files it creates in Google Drive)
   - `https://www.googleapis.com/auth/gmail.readonly` (lets Autocent read bank alert emails without sending, editing, or deleting any mail)
3. Click Update, then Save.

If you only want Google Drive backups, you can skip `gmail.readonly` (or leave the Gmail permission box unchecked during sign-in).

### Publish your app to "In production" (important)

If you leave the publishing status on Testing, Google expires your refresh token every 7 days and forces you to sign in again every week.

1. Open Audience (or OAuth consent screen).
2. Under Publishing status, click Publish App.
3. Confirm the popup to move the app to In production.
4. Ignore any prompt asking you to submit for verification. You do not need to verify a personal project, and verification is what triggers Google's review process and security assessment costs.

## Step 5: Create an Android OAuth Client ID

1. Open Clients (or APIs & Services -> Credentials -> Create Credentials -> OAuth client ID).
2. Set Application type to Android.
3. Give it a name like `Autocent Android`.
4. Paste the Package name you copied from Autocent (for example, `dev.autocent` or `dev.autocent.debug`).
5. Paste the SHA-1 certificate fingerprint you copied from Autocent.
6. If Advanced settings is visible on this form, expand it and turn on Enable custom URI scheme (Autocent uses `<package-name>:/oauth2redirect` for browser PKCE sign-in).
7. Click Create, then copy the generated Client ID (it ends with `.apps.googleusercontent.com`).
8. If Advanced settings was not shown during creation, click your new Android client in the Clients list to open its settings, expand Advanced settings, turn on Enable custom URI scheme, and click Save. Wait 1 to 5 minutes for Google to propagate this change before signing in.

You do not need a client secret. Autocent uses browser OAuth 2.0 with PKCE, so no secret is stored in the app and it works on GrapheneOS, CalyxOS, F-Droid, and standard Android alike.

## Step 6: Paste the Client ID and sign in inside Autocent

1. Back in Autocent, go to Settings, then SMS & Email Tracking, then Email Sync.
2. Under the Google OAuth 2.0 card, paste your Client ID into the Google OAuth Client ID field (if your build hides it by default, tap Advanced: Custom Client ID first).
3. Tap Sign in with Google.
4. Your browser opens Google's sign-in page. Choose your Gmail account.
5. When the red "Google hasn't verified this app" warning appears, tap Advanced, then tap Go to Autocent Personal (unsafe). Remember, you created this project yourself.
6. Check the boxes for Google Drive file access and read-only Gmail access, then tap Continue.
7. Your browser redirects back into Autocent. You should now see "Connected as you@gmail.com".

## Keeping Drive backups and IMAP separate

You can connect Google OAuth 2.0 strictly for Google Drive backups and use [IMAP + App Password](imap-app-password-setup.md) or [Self-Hosted Email Bridge](email-bridge-setup.md) for your bank alert inbox at the same time. Autocent keeps both connections independent. If you intentionally leave out Gmail access, you can safely ignore the "Connected for Drive only" notice.

## Common problems

- `Error 400: redirect_uri_mismatch` or `invalid_request`: make sure Enable custom URI scheme is turned on inside your Android OAuth client in Google Cloud Console, and check that the package name matches the exact APK you installed (`dev.autocent` vs `dev.autocent.debug`).
- `Error 401: invalid_client`: double-check that you copied the full Client ID ending in `.apps.googleusercontent.com` with no extra spaces or line breaks.
- `Error 403: access_denied` or expired login every 7 days: check that Publishing status is set to In production, not Testing. If you prefer staying in Testing, add your Gmail address under Test users.
- Connected for Drive only warning in Autocent: tap Reconnect with Gmail access so both `drive.file` and `gmail.readonly` scopes are granted. (Ignore this warning if you intentionally use OAuth only for Google Drive backups alongside IMAP or Email Bridge.)
- Sign-in works, but no emails sync: check the Supported Email Banks card on Email Sync (currently HDFC Bank out of the box), and confirm Gmail API is enabled in your Google Cloud project.
- Want faster background delivery after connecting? Pair with [Self-Hosted Email Bridge](email-bridge-setup.md) or [Real-Time Wake-up via ntfy](email-ntfy-setup.md).
