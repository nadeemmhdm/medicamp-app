# MEDICAMP — Security Architecture

## Authentication & Authorization
1. **Firebase Authentication** (Email/Password) is required for all staff operations.
2. **Role Verification:** After sign-in, the app reads `/staff/{uid}` (with backward-compatible fallback to `/admins/{uid}`). Accounts without an active staff entry are immediately signed out and rejected.
3. **Revocation Handling:** `AuthRepository.observeAuthStaff()` listens to `/staff/{uid}` in real time; disabling a staff account immediately signs the user out.
4. **No Self-Assigned Roles:** Staff accounts can only be provisioned by an existing Admin or via Firebase Console.

## Database Security Rules (`database.rules.json`)
- **Public Registration Preserved:** Unauthenticated website visitors can still read `/campSettings` and perform create-only writes to `/registrations/{regKey}`, `/registrationLocks/{dedupeKey}`, and `/qrIndex/{qrToken}`.
- **Zero Public PII:** `/registrations` and `/attendance` cannot be read without an active `admin` or `volunteer` staff account.
- **Least Privilege:**
  - Volunteers can read `/registrations` and `/qrIndex`, update `/attendance/{regKey}` (validated: blood test requires camp check-in; verified blood group must be one of the 8 valid types), and append to `/auditLogs`.
  - Volunteers cannot modify `/campSettings`, `/staff`, or delete records.
  - `/auditLogs` is strictly append-only (`!data.exists() && newData.exists()`) and validates `changedByUid === auth.uid`.
- **Race-Condition Protection:** Camp attendance, blood test attendance, verified blood group, and doctor visits use Firebase `runTransaction` on `/attendance/{regKey}`.
