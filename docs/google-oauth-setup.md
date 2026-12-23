# Set up Google OAuth 2.0 with your own Client ID

Google OAuth 2.0 lets one Gmail sign-in power both read-only bank email sync and Google Drive cloud backups inside Autocent.

Because Autocent is free and open source with no paid developer backend or Google verification subscription, it does not ship a shared commercial Client ID that works for every user. Instead, you create your own free Client ID in Google Cloud Console and paste it into the app. It takes about 5 to 10 minutes once.

If you do not need Google Drive backups, [IMAP with an App Password](imap-app-password-setup.md) is quicker to set up and skips Google Cloud altogether. For a side-by-side breakdown, read [IMAP vs Google OAuth 2.0](email-sync-oauth-vs-imap.md).

## Why you will see a red warning banner

When you publish your own OAuth app in Google Cloud Console without paying for a formal security audit (which Google requires for restricted scopes like Gmail), Google shows a red warning screen that says "Google hasn't verified this app" the first time you sign in.

That warning is expected and safe to click past here because:

- You are the developer who created that Client ID in your own Google Cloud project.
- Only you and the test accounts you allow can use your Client ID.
- Your tokens go straight between Google and Autocent on your phone. Autocent has no server sitting in the middle.

Publishing the app to "In production" without paying for verification keeps it free for personal use (Google allows up to 100 unverified users on your own project) and stops your login from expiring every 7 days.

![Google unverified app red warning screen with Advanced link](images/email-guides/oauth-07-unverified-banner.png)

## Step 1: Gather your app details from Autocent

Before opening Google Cloud Console, copy two values directly from Autocent:

1. Open Autocent and go to Settings, then SMS & Email Tracking, then Email Sync.
2. Scroll to the Google OAuth 2.0 card.
3. Expand App details for Google Cloud Console.
4. Keep this screen handy or copy both values into a note:
   - Package name (usually `dev.autocent` for release builds, or `dev.autocent.debug` for debug builds).
   - SHA-1 certificate fingerprint (calculated automatically from your installed APK).

![Autocent Google OAuth card showing expandable App details for Google Cloud Console](images/email-guides/oauth-01-autocent-app-details.png)

If you ever switch from a debug build to a release build (or from a self-built APK to an official signed release), the package name or SHA-1 can change. You can add another Android OAuth client inside the same Google Cloud project if needed.

## Step 2: Create a free Google Cloud project

1. Open [console.cloud.google.com](https://console.cloud.google.com) on a computer (easier than mobile) and sign in with your Google account.
2. Click the project selector near the top-left corner of the toolbar.
3. Click New Project.
4. Name it something recognizable, like `Autocent Personal`.
5. Click Create, then wait a few seconds and select that new project from the project selector.

No billing account or credit card is required.

![Google Cloud Console New Project dialog](images/email-guides/oauth-02-new-project.png)

## Step 3: Enable the Gmail API and Google Drive API

1. Open the left menu and go to APIs & Services, then Library.
2. Search for `Gmail API`, open it, and click Enable.
3. Go back to Library, search for `Google Drive API`, open it, and click Enable.

![Google Cloud API Library showing Gmail API and Google Drive API](images/email-guides/oauth-03-enable-apis.png)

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

![Google Cloud Data Access page showing drive.file and gmail.readonly scopes](images/email-guides/oauth-04-scopes.png)

### Publish your app to "In production" (important)

If you leave the publishing status on Testing, Google expires your refresh token every 7 days and forces you to sign in again every week.

1. Open Audience (or OAuth consent screen).
2. Under Publishing status, click Publish App.
3. Confirm the popup to move the app to In production.
4. Ignore any prompt asking you to submit for verification. You do not need to verify a personal project, and verification is what triggers Google's review process and security assessment costs.

![Google Cloud Audience page showing Publishing status set to In production](images/email-guides/oauth-05-publish-production.png)

## Step 5: Create an Android OAuth Client ID

1. Open Clients (or APIs & Services -> Credentials -> Create Credentials -> OAuth client ID).
2. Set Application type to Android.
3. Give it a name like `Autocent Android`.
4. Paste the Package name you copied from Autocent (for example, `dev.autocent` or `dev.autocent.debug`).
5. Paste the SHA-1 certificate fingerprint you copied from Autocent.
6. Expand Advanced settings and turn on Enable custom URI scheme (Autocent uses `<package-name>:/oauth2redirect` for browser PKCE sign-in).
7. Click Create.
8. Copy the generated Client ID. It ends with `.apps.googleusercontent.com`.

You do not need a client secret. Autocent uses browser OAuth 2.0 with PKCE, so no secret is stored in the app and it works on GrapheneOS, CalyxOS, F-Droid, and standard Android alike.

![Google Cloud Create Android OAuth Client ID form with custom URI scheme enabled](images/email-guides/oauth-06-android-client-id.png)

## Step 6: Paste the Client ID and sign in inside Autocent

1. Back in Autocent, go to Settings, then SMS & Email Tracking, then Email Sync.
2. Under the Google OAuth 2.0 card, paste your Client ID into the Google OAuth Client ID field (if your build hides it by default, tap Advanced: Custom Client ID first).
3. Tap Sign in with Google.
4. Your browser opens Google's sign-in page. Choose your Gmail account.
5. When the red "Google hasn't verified this app" warning appears, tap Advanced, then tap Go to Autocent Personal (unsafe). Remember, you created this project yourself.
6. Check the boxes for Google Drive file access and read-only Gmail access, then tap Continue.
7. Your browser redirects back into Autocent. You should now see "Connected as you@gmail.com".

![Google OAuth consent screen showing both requested permission checkboxes](images/email-guides/oauth-08-consent-checkboxes.png)

## Keeping Drive backups and IMAP separate

You can connect Google OAuth 2.0 for Google Drive backups and still use [IMAP + App Password](imap-app-password-setup.md) for a different email inbox at the same time. Autocent keeps both connections independent.

## Common problems

- `Error 400: redirect_uri_mismatch` or `invalid_request`: make sure Enable custom URI scheme is turned on inside your Android OAuth client in Google Cloud Console, and check that the package name matches the exact APK you installed (`dev.autocent` vs `dev.autocent.debug`).
- `Error 400: invalid_client`: double-check that you copied the full Client ID ending in `.apps.googleusercontent.com` with no extra spaces or line breaks.
- `Error 403: access_denied` or expired login every 7 days: check that Publishing status is set to In production, not Testing. If you prefer staying in Testing, add your Gmail address under Test users.
- Connected for Drive only warning in Autocent: tap Reconnect with Gmail access so both `drive.file` and `gmail.readonly` scopes are granted.
- Sign-in works, but no emails sync: check the Supported Email Banks card on Email Sync (currently HDFC Bank out of the box), and confirm Gmail API is enabled in your Google Cloud project.
- Want faster background delivery after connecting? Pair with [Self-Hosted Email Bridge](email-bridge-setup.md) or [Real-Time Wake-up via ntfy](email-ntfy-setup.md).
