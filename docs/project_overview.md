# Project overview

## Architecture
Classic layered MVC on Jakarta EE 10 (Tomcat 10.1):

```
Browser (JSP + Bootstrap 5 + small JS)
   |  HTTP
Filters:  SecurityHeadersFilter -> CsrfFilter -> AuthFilter (role + active-account check)
Servlets (controllers): Auth, Register, Setup, Student, Warden, Admin, Security, Report, Notification
Services (business rules, transactions): Auth, User, Outpass, Qr, Gate, Overdue(+Monitor), Notification, Email, Report, Audit
DAOs (SQL): UserDao, OutpassDao, GateLogDao          Pure rules: GateRules (unit tested)
db: Database (HikariCP pool), Jdbc (prepared-statement helper, transactions)
MySQL 8: hostel_outpass_db
```
Packages: `com.hostel.outpass.{model,dao,db,servlet,filter,service,util,listener}`.
Models are the enums `Role`, `OutpassStatus`, `GateEvent` and the session principal `AuthUser`; table rows are
returned as maps so JSP EL can read them directly (a deliberate simplification to keep the code small).

## Database (hostel_outpass_db)
| Table | Purpose |
|---|---|
| students, wardens, administrators, security_staff | one table per role; PBKDF2 password hashes; ACTIVE/INACTIVE |
| outpass_applications | request + decision + actual OUT/IN times; status lifecycle |
| outpass_qr_tokens | one random 256-bit token per approved outpass (status ACTIVE/USED/REVOKED/EXPIRED) |
| gate_logs | one row per OUT and per IN; `UNIQUE(outpass_id, event_type)` |
| notifications | in-app alerts, one row per recipient, `UNIQUE(dedupe_key)` |
| overdue_alerts | exactly one alert per overdue outpass (`UNIQUE(outpass_id)`) |
| audit_logs | who did what, when, from which IP |

Status lifecycle: `PENDING -> APPROVED | REJECTED | CANCELLED | EXPIRED`; `APPROVED -> REVOKED` (before OUT) `| EXPIRED`
(never used) `| COMPLETED` (IN recorded) `| OVERDUE` (OUT, no IN, past return time); `OVERDUE -> COMPLETED` (late IN).

Consistency guarantees: approval, gate recording, overdue marking and revocation run in transactions. The gate
transaction locks the application row (`SELECT ... FOR UPDATE`), re-validates, then inserts the log; the unique key makes
a duplicate OUT or duplicate IN impossible even with simultaneous scans. IN requires an existing OUT (checked in
`GateRules`/`GateService`).

## QR design
The QR image contains only a random token (no student data). The server looks the token up on every scan and decides
using the database (application status, token status, student status, gate_logs, time window). The image is never trusted.
Tokens are stored in clear text because the student dashboard must re-render the QR; a stolen token is still useless
once the outpass is used/expired/revoked, and it is only accepted from logged-in security staff.

## Security design
- PBKDF2-HMAC-SHA256 (310,000 iterations, per-password salt); constant-time comparison; login throttling (5 failures / 15 min).
- Server-side role check on every protected URL (`AuthFilter`) + active-account re-check on every request.
- Students' queries are scoped by the session's student id, never by a request parameter.
- CSRF token on every POST (form field or `X-CSRF-Token` header); session id rotated at login; HttpOnly cookie.
- Prepared statements only; output escaped with `<c:out>`; JSON escaped; CSV formula-injection guard.
- CSP and other security headers; no inline scripts; `Cache-Control: no-store` for dynamic pages.
- No default credentials in code: first admin via one-time `/setup` guarded by `OUTPASS_SETUP_TOKEN`.

## Overdue monitor
`OverdueMonitor` (ScheduledExecutorService, fixed delay, daemon thread) is started/stopped by `AppLifecycleListener`.
Each run: (1) find APPROVED passes with an OUT row, no IN row and a past return time -> set OVERDUE, create one
`overdue_alerts` row, notify student + all active wardens/admins/security (dedupe keys prevent repeats), optional email;
(2) mark unused PENDING/APPROVED passes whose window ended as EXPIRED and expire their tokens.
When the student returns, the IN transaction marks the pass COMPLETED (late flag) and resolves the alert.

## Known limitations
- Time zone: the JVM/Tomcat clock is the reference; keep Tomcat and MySQL on the same time zone.
- Student photos are a validated URL field, not an upload feature.
- Admin accounts are created only by `/setup` (cannot be created or disabled from the UI, by design).
- Broadcast-style alerts are fan-out rows per user; no push/SMS. E-mail is optional and untested here.
- Bootstrap and html5-qrcode load from the jsDelivr CDN; self-host them for offline/campus-LAN use.
