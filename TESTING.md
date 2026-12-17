# MEDICAMP — Testing Guide

## Unit Tests (`app/src/test/java/com/medicamp/app/`)
- `QrPayloadParserTest`: Verifies parsing of website JSON QR payloads (`buildQrPayload`), raw `MCQR-...` tokens, raw `MC-YYYY-NNNNN` IDs, rejection of invalid/foreign QR payloads, and round-trip payload generation.
- `StatsCalculatorTest`: Verifies all 8 live dashboard KPIs (Total, Today, Attended, Pending, Blood Donors, Blood Tests Completed, Doctor Visits, Pending Doctor Visits).
- `WhatsAppAndCsvTest`: Verifies Indian mobile normalization for WhatsApp (`wa.me`), RFC-4180 CSV escaping, and `StaffRole` wire parsing.

## Running Tests
```bash
./gradlew test
./gradlew lintDebug
./gradlew assembleDebug
./gradlew assembleRelease
```

## CI Verification
Every push and pull request runs `.github/workflows/android-build.yml`, executing unit tests, Android Lint, Debug APK build, and Release APK build.
