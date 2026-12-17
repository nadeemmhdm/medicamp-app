# MEDICAMP — Native Android Admin & Volunteer App

Production-oriented native Android (Kotlin + Jetpack Compose + Material 3) companion application for the **MEDICAMP Medical Camp Registration System** (`https://github.com/nadeemmhdm/medicamp`).

## Key Features
- **Single Backend:** Connects directly to the existing MEDICAMP Firebase Authentication & Firebase Realtime Database without duplicating or overwriting website registration records.
- **Role-Based Access:** Unified login screen routing **Admin** and **Volunteer** roles with live account revocation.
- **Admin Dashboard:** 8 live KPIs, participant search/filter/sort/pagination, Medical Camp ID Card (PDF/PNG/Print), 7 local report exports (PDF/CSV/Excel), WhatsApp sharing workflow, Camp & 10-Department settings editor, Blood Donors registry, Staff provisioning, and Audit History with controlled corrections.
- **Volunteer Dashboard:** CameraX + ML Kit live QR scanner (flashlight, camera switch, website-compatible QR JSON + raw token/ID), transactional Camp Check-in, Blood Test attendance, Verified Blood Group update, and Doctor Visit tracking (max 2 registered departments).
- **Bilingual:** Instant English & Malayalam (`ml`) switching, Light & Dark themes, responsive Phone & Tablet layouts, and offline persistence indicator.

## Documentation
- [ANDROID_COMPATIBILITY_REPORT.md](ANDROID_COMPATIBILITY_REPORT.md)
- [ANDROID_SETUP.md](ANDROID_SETUP.md)
- [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md)
- [SECURITY.md](SECURITY.md)
- [TESTING.md](TESTING.md)
