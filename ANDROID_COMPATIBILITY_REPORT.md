# MEDICAMP — Android Compatibility & Website Audit Report

**Audited Repository:** `https://github.com/nadeemmhdm/medicamp`  
**Audit Date:** 2026-12-17  
**Target Platform:** Native Android (Kotlin, Jetpack Compose, Material 3, Firebase Auth + Realtime Database)

---

## 1. Existing Website Architecture

- **Frontend Stack:** React 19, TypeScript, Vite 8, Tailwind CSS 4, Framer Motion, Lucide React, `qrcode` (`1.5.4`).
- **Backend / Persistence:** Firebase Web SDK (`13.5.1`) — **Firebase Authentication** (Email/Password) and **Firebase Realtime Database (RTDB)** only. No Cloud Firestore, no Firebase Storage, no custom backend server in production (deployed via Firebase Hosting from `dist/`).
- **Bilingual Support:** English (`en`) and Malayalam (`ml`) via `src/i18n/translations.ts`, toggled live in `TopBar.tsx`.
- **Routing:** Single-page app with `#admin` hash route for `AdminPortal.tsx`.

---

## 2. Actual Firebase Realtime Database Paths

From `database.rules.json` and `src/services/campService.ts`:

| RTDB Path | Access (Existing) | Purpose |
|---|---|---|
| `/admins/{uid}` | Read: `auth.uid === $uid`; Write: `false` (Console/Admin SDK only) | Boolean `true` marking authorized Admin UIDs. |
| `/campSettings/banner` | Read: `true` (public); Write: Admin | Hero banner config (`titleEn`, `titleMl`, `subtitleEn`, `subtitleMl`, `dateEn`, `dateMl`, `venueEn`, `venueMl`, `hoursEn`, `hoursMl`, `ctaEn`, `ctaMl`, `imageUrl`, `visible`, `updatedAt`). |
| `/campSettings/departments/{deptKey}` | Read: `true` (public); Write: Admin | 10 configurable doctor departments (`order` 1..10). |
| `/counters/registrationSeq` | Read: `true`; Write: `true` (strictly `+1` increment validated) | Atomic sequential counter for `MC-YYYY-NNNNN` IDs. |
| `/registrations/{regKey}` | Read: Admin only; Write: Create-only (`!data.exists()`) for public, or Admin | Full participant registration records, indexed on `createdAt`, `registrationId`, `mobile`, `status`. |
| `/registrationLocks/{dedupeKey}` | Read: Admin only; Write: Create-only (`!data.exists()`) | SHA-256 deduplication lock keyed by `CAMP_EDITION|mobile|normalizedName`. |
| `/qrIndex/{qrToken}` | Read: Admin only; Write: Create-only or Admin | Fast lookup mapping `qrToken` → `{ registrationId, regKey, status, createdAt }`. |

---

## 3. Registration Data Model (`RegistrationRecord`)

Every record under `/registrations/{regKey}` contains:

- **Identifiers:** `registrationId` (`MC-YYYY-NNNNN`), `qrToken` (`MCQR-<32 hex chars>`)
- **Personal:** `fullName` (2–120 chars), `age` (1–120), `gender` (`male` | `female` | `other` | `prefer_not_to_say`), `mobile` (`^[6-9][0-9]{9}$`), `email` (optional), `place` (2–120 chars), `emergencyContact` (optional)
- **Medical:** `hasMedicalConditions` (boolean), `medicalConditions` (array of `MedicalConditionKey`: `diabetes`, `hypertension`, `asthma`, `heart_disease`, `thyroid`, `kidney_care`, `allergies`, `on_medication`), `medicalNotes` (optional)
- **Departments:** `selectedDepartments` (1–2 dept IDs), `selectedDepartmentNamesEn`, `selectedDepartmentNamesMl`
- **Blood:** `bloodDonationWillingness` (`yes` | `no` | `maybe`), `bloodGroup` (`A+`, `A-`, `B+`, `B-`, `AB+`, `AB-`, `O+`, `O-`, `unknown`)
- **Metadata:** `privacyConsent` (`true`), `status` (`registered` | `checked_in` | `completed`), `language` (`en` | `ml`), `campEdition` (`MEDICAMP-2026`), `createdAt` (epoch ms)

---

## 4. Authentication Implementation

- Uses Firebase Authentication `signInWithEmailAndPassword(auth, email, password)`.
- Authorization checks `/admins/{uid} === true` in RTDB.
- **Gap:** No Volunteer role exists in the website; only `/admins/{uid}` is defined.

---

## 5. QR Format & Unique ID Format

- **Unique ID (`buildRegistrationId`):** `MC-${year}-${String(sequence).padStart(5, '0')}` (e.g., `MC-2026-00042`). RTDB rules validate `/^MC-[0-9]{4}-[0-9A-Z]{4,10}$/`.
- **QR Token (`generateSecureQrToken`):** `MCQR-` + 16 random bytes in uppercase hex (37 chars total). RTDB rules validate length `16..128`.
- **QR Code Payload (`buildQrPayload` in `src/lib/qrPass.ts`):**
  ```json
  {
    "app": "MEDICAMP",
    "id": "MC-2026-00042",
    "token": "MCQR-A1B2C3D4E5F60718293A4B5C6D7E8F90",
    "name": "Participant Name",
    "depts": ["general-medicine", "cardiology"]
  }
  ```
- **Android Compatibility Requirement:** The Android QR scanner MUST parse this JSON format (extracting `token` and/or `id`), AND also support plain `MCQR-...` tokens or `MC-YYYY-NNNNN` registration IDs. Android must never invent an incompatible QR format.

---

## 6. Department Data Structure

- Exactly **10** departments (`order` 1..10) under `/campSettings/departments/{deptId}`:
  1. `general-medicine` (Desk 01)
  2. `cardiology` (Desk 02)
  3. `pediatrics` (Desk 03)
  4. `orthopedics` (Desk 04)
  5. `gynecology` (Desk 05)
  6. `ophthalmology` (Desk 06)
  7. `dermatology` (Desk 07)
  8. `ent` (Desk 08)
  9. `dental` (Desk 09)
  10. `diabetology` (Desk 10)
- Each department has `id`, `order`, `nameEn`, `nameMl`, `descriptionEn`, `descriptionMl`, `doctorEn`, `doctorMl`, `roomLabel`, `active`.
- Public attendees can select **1 or 2** active departments (`MAX_DEPARTMENT_SELECTIONS = 2`).

---

## 7. Missing Functionality (To Be Added Without Breaking Website)

1. **Staff Role Management (`/staff/{uid}`):** Distinguish `admin` vs `volunteer`, with `active` boolean status, `name`, `email`, `assignedBy`, `createdAt`.
2. **Granular Attendance (`/attendance/{regKey}`):**
   - Camp check-in (`campCheckedIn`, `campCheckedInAt`, `campCheckedInBy`)
   - Blood test attendance (`bloodTestCompleted`, `bloodTestAt`, `bloodTestBy`)
   - Verified blood group (`verifiedBloodGroup`, `verifiedBloodGroupAt`, `verifiedBloodGroupBy`) — kept strictly separate from `registrations/{regKey}/bloodGroup`.
   - Doctor visits (`doctorVisits/{deptId}` with `visited`, `visitedAt`, `visitedBy`) — restricted to `selectedDepartments` (max 2).
3. **Append-Only Audit Logs (`/auditLogs/{logId}`):** Tracks `participantRegKey`, `registrationId`, `action`, `previousValue`, `newValue`, `changedByUid`, `timestamp`, `reason`.
4. **WhatsApp / Message Logs (`/messageLogs/{logId}`):** Tracks confirmation shares/messages sent by staff.
5. **Extended Camp Settings (`/campSettings/extra`):** Optional `instructionsEn`, `instructionsMl`, `teamContacts`, `registrationOpen` without altering `/campSettings/banner` or `/campSettings/departments` schemas.

---

## 8. Required Android Integration & Security Rules Changes

1. **Preserve all existing paths:** Never rename or restructure `/registrations`, `/qrIndex`, `/registrationLocks`, `/counters`, `/campSettings/banner`, `/campSettings/departments`, or `/admins`.
2. **Backward-compatible check-in sync:** When Android marks camp attendance, it updates `/attendance/{regKey}` AND updates `/registrations/{regKey}/status` to `"checked_in"` and `/qrIndex/{qrToken}/status` to `"checked_in"` so the website Admin Portal stays 100% in sync.
3. **Updated `database.rules.json`:**
   - Grant active `volunteer` or `admin` staff read access to `/registrations`, `/qrIndex`, `/attendance`, and `/campSettings`.
   - Restrict `/campSettings` writes, `/staff` writes, and `/registrations` full edits to `admin` only.
   - Allow `volunteer` + `admin` to create/update `/attendance/{regKey}` with strict validation (camp check-in before blood test or doctor visit, max 2 doctor visits, only selected departments) and append-only `/auditLogs`.
   - Keep public registration create-only rules (`!data.exists() && newData.exists()`) intact so the website registration form continues working seamlessly.
