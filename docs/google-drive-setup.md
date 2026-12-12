# Google Drive upload setup

Direct Drive Upload requires a Google Cloud project controlled by the app owner. This is not configured by GitHub Actions.

1. Enable Google Drive API: https://console.cloud.google.com/apis/library/drive.googleapis.com
2. Configure Google Auth Platform branding, audience and data access. Use scope https://www.googleapis.com/auth/drive.file . Add the Google account as a test user if the consent screen is in testing mode.
3. Create an Android OAuth client with package com.alimiacashmemo.ap2 and SHA-1 of the actual installed APK signing certificate. See the APK signature step in the build logs. Use a securely managed stable signing key for future distribution; debug runner certificates can change. Do not publish private signing keys.
4. Install the matching APK, open Drive Upload, select an account and grant access. Repeat uploads do not need a file picker when authorization remains valid. A verified successful response displays the file name; search My Drive for Electric-Hisab-Backup.
5. Test denied authorization, offline upload, successful upload and restore using a second device. Backups contain private customer details, not PDF/PNG exports. No background sync. Keep the file private.

References: https://developer.android.com/identity/authorization and https://developers.google.com/workspace/drive/api/guides/manage-uploads
