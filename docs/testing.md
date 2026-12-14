# Testing

## A. Automated tests (`mvn test`)
| Class | Covers |
|---|---|
| `GateRulesTest` | valid OUT/IN, too early, window ended, pending/rejected/cancelled/revoked/expired, **duplicate OUT prevention**, **IN without OUT prevention**, late IN, **reuse of completed outpass**, inactive student, overdue and expiry rules |
| `OutpassRequestValidationTest` | return before departure, equal times, past departure, missing fields, max length |
| `PasswordUtilTest` | hashing, salting, no plaintext, malformed hashes |
| `ValidationUtilTest` | email, phone, register no., name, password policy, photo URL, date parsing, CSV injection guard |
| `TokenAndJsonTest` | token uniqueness/format, outpass code format, JSON escaping, login throttle |
| `QrServiceTest` | real ZXing round trip: generate PNG -> decode -> same token |

### What was actually executed when this project was produced
- Compilation of all main and test sources with the JDK 17+ compiler **against hand-written API stubs** (no Maven, no network): passed.
- 37 test methods (all classes above except `QrServiceTest`) executed with a minimal stand-in runner: **37 passed, 0 failed**.
- The demo password hashes in `database/sample_data.sql` were verified against `PasswordUtil.verify`: passed.
- **Not executed:** `mvn` build, JUnit/Surefire, `QrServiceTest` (needs real ZXing), any MySQL query, JSP rendering,
  Tomcat deployment, the browser camera scanner, the scheduler against a database, e-mail.
Treat everything in section B as *to be run by you*.

## B. Manual test plan (expected results)
Prepare: load `schema.sql` + `sample_data.sql`, deploy, open two browsers (or one normal + one private window).

| # | Test | Steps | Expected |
|---|---|---|---|
| 1 | Student creation | Admin > Accounts > Add student; open `/register` | account created and can sign in; `/register` only redirects to login with a notice |
| 2 | Duplicate prevention | admin adds the same register no. or email again | error "already registered" |
| 3 | Validation | admin form with bad email / short password | field messages, nothing saved |
| 4 | Login / invalid login | wrong password | "Invalid credentials"; 5 failures -> blocked 15 min |
| 5 | Logout | sign out, press browser Back | login page, no cached dashboard |
| 6 | RBAC | as student open `/warden/dashboard`, `/admin/dashboard`, `/security/dashboard`, `/reports/` | 403 each |
| 7 | RBAC (data) | student opens `/student/pass?id=<another student's id>` and `/student/qr?id=...` | 404 |
| 8 | RBAC (action) | student POSTs to `/warden/approve` (e.g. with curl + own session) | 403 |
| 9 | Outpass submit | student submits valid request | status PENDING, warden gets an alert |
| 10 | Invalid dates | return earlier than departure; departure in the past | rejected with message |
| 11 | Cancel | cancel a PENDING request | status CANCELLED; approved ones have no cancel button |
| 12 | Reject | warden rejects without reason / with reason | reason required; student sees remark; QR not available |
| 13 | Approve + QR | warden approves | student dashboard shows QR; `/student/pass` printable |
| 14 | Valid scan OUT | security scans (or pastes token) inside the window | green VALID, then *Record OUT* writes a gate row |
| 15 | Duplicate OUT | scan again after OUT | action offered is IN, never OUT; two quick clicks on Record create one row |
| 16 | Valid IN | scan again, record IN | status COMPLETED, student sees OUT and IN |
| 17 | Reuse | scan the same QR after IN | INVALID: already used |
| 18 | Invalid QR | paste random 43 characters / other text | INVALID: unknown / not a valid QR |
| 19 | Unapproved | use the token logic on a pending/rejected request (no QR exists) | cannot be scanned |
| 20 | Too early / expired | pass whose window has not started / has ended | INVALID with reason |
| 21 | Revoke | warden revokes an approved, unused pass; scan it | INVALID: revoked |
| 22 | Overdue | create a pass with a return time 2-3 min ahead, record OUT, wait; (or *Run check now*) | status OVERDUE; alert for student, wardens, admins, security; shown on overdue pages; only ONE alert however many runs |
| 23 | Late return | record IN for the overdue pass | COMPLETED, flagged LATE, alert resolved, warden notified |
| 24 | Expiry | approved pass never used, window ends | EXPIRED, token no longer works |
| 25 | Camera denied | deny permission / open over plain http on another PC | clear message; manual entry still works |
| 26 | Reports | `/reports/` with date range and search | counts, date-wise rows, search results, CSV export |
| 27 | Audit | `/admin/audit` | login, approvals, gate events, rejected scans listed |
| 28 | Deactivate | admin deactivates a logged-in student | next request signs the student out |
| 29 | DB failure | stop MySQL, open a page | friendly error page / message, no stack trace |
| 30 | CSRF | POST to any form without the token | 403 |
| 31 | Parent number | student submits without a parent number, with a bad number, or with their own number | rejected with a message |
| 32 | Parent verification | warden opens the request: Approve is disabled; records the call; Approve now works; forcing POST `/warden/approve` before verifying | server refuses ("Verify the parent...") |
| 33 | Parent says no | warden rejects with the reason | student sees the reason |
| 34 | Forgot password | each login page: key link -> enter a login -> message; admin sees an alert; admin resets password | generic message for unknown logins; max 5 requests / 15 min / IP |

Record your own results (pass/fail, date) in a copy of this table for your project report.
