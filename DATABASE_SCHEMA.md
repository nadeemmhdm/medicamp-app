# MEDICAMP — Firebase Realtime Database Schema

This Android app connects to the **exact same Firebase Realtime Database** used by the MEDICAMP registration website (`https://github.com/nadeemmhdm/medicamp`).

## Existing Website Paths (Preserved Unchanged)

| Path | Description |
|---|---|
| `/admins/{uid}` | Boolean `true` for Admin UIDs |
| `/campSettings/banner` | Camp title, subtitle, date, venue, hours, CTA, imageUrl, visible |
| `/campSettings/departments/{deptId}` | 10 configurable doctor departments (`order` 1..10) |
| `/counters/registrationSeq` | Atomic registration ID counter (`MC-YYYY-NNNNN`) |
| `/registrations/{regKey}` | Participant registration records |
| `/registrationLocks/{dedupeKey}` | SHA-256 duplicate prevention locks |
| `/qrIndex/{qrToken}` | Fast lookup index for QR tokens |

## Additive Android Extension Paths

| Path | Description |
|---|---|
| `/staff/{uid}` | Staff profile (`uid`, `email`, `name`, `role`: `admin` \| `volunteer`, `active`, `canCorrectAttendance`, `createdAt`, `createdBy`) |
| `/attendance/{regKey}` | Camp check-in (`campCheckedIn`, `campCheckedInAt`, `campCheckedInBy`), Blood test (`bloodTestCompleted`, `bloodTestAt`, `bloodTestBy`), Verified blood group (`verifiedBloodGroup`, `verifiedBloodGroupAt`, `verifiedBloodGroupBy`), Doctor visits (`doctorVisits/{deptId}`) |
| `/auditLogs/{logId}` | Append-only audit trail (`participantRegKey`, `registrationId`, `action`, `previousValue`, `newValue`, `changedByUid`, `changedByEmail`, `timestamp`, `reason`) |
| `/messageLogs/{logId}` | WhatsApp confirmation share/chat logs |
| `/campSettings/extra` | Camp instructions (`instructionsEn`, `instructionsMl`), `teamContacts`, `registrationOpen` |
