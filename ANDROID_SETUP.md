# MEDICAMP Android Setup Guide

## Prerequisites
- Android Studio Ladybug (2024.2+) or JDK 17+
- Access to the existing MEDICAMP Firebase project (same project as `https://github.com/nadeemmhdm/medicamp`)

## 1. Connect to Existing Firebase Project
1. Open Firebase Console for your existing MEDICAMP project.
2. Add an Android app with package name `com.medicamp.app` (and `com.medicamp.app.debug` for debug builds if desired).
3. Download `google-services.json` and place it at `app/google-services.json` (see `app/google-services.example.json` for structure).
   - **Note:** `app/google-services.json` is gitignored so real credentials are never committed.
   - For GitHub Actions CI, add the base64-encoded or raw `google-services.json` as a repository secret named `GOOGLE_SERVICES_JSON`.

## 2. Deploy Updated Security Rules
Deploy `database.rules.json` to your existing Firebase Realtime Database:
```bash
npx firebase-tools deploy --only database
```

## 3. Initial Admin Account
- Existing website admins listed in `/admins/{uid}: true` automatically have Admin access in the Android app.
- To add additional Admins or Volunteers, sign in as Admin in the Android app and use the **Staff** tab, or add `/staff/{uid}` in Firebase Console.

## 4. Build APKs Locally
```bash
./gradlew assembleDebug
./gradlew assembleRelease
```
