# Module documentation

| # | Module | URLs | Main classes |
|---|---|---|---|
| 1 | Student login (accounts are created only by the admin; `/register` is disabled) and forgot-password requests | `/login/student`, `/forgot/*`, `/logout` | AuthServlet, ForgotPasswordServlet, UserService, AuthService, PasswordUtil |
| 2 | Warden login & dashboard | `/login/warden`, `/warden/dashboard`, `/warden/review`, `/warden/history` | WardenServlet, OutpassDao |
| 3 | Admin login & dashboard | `/login/admin`, `/setup`, `/admin/*` | AdminServlet, SetupServlet, UserService |
| 4 | Outpass application | `/student/apply`, `/student/cancel` | StudentServlet, OutpassService |
| 5 | Parent verification, approval / rejection | `/warden/verify-parent`, `/warden/approve`, `/warden/reject`, `/warden/revoke` | OutpassService |
| 6 | QR generation | `/student/qr`, `/student/pass` | QrService (ZXing), TokenUtil |
| 7 | Security gate | `/security/dashboard`, `/security/validate`, `/security/record`, `/security/decode`, `/security/history` | SecurityServlet, GateService, GateRules, scanner.js |
| 8 | Overdue detection & alerts | scheduler + `/warden/overdue`, `/admin/overdue` | OverdueMonitor, OverdueService, NotificationService |
| 9 | Student dashboard & history | `/student/dashboard`, `/student/history`, `/student/profile` | StudentServlet |
| 10 | Reports & audit | `/reports/`, `/reports/export`, `/admin/audit` | ReportServlet, ReportService, AuditService |

## Who can open what
| Area | Role |
|---|---|
| `/student/*` | STUDENT |
| `/warden/*` | WARDEN |
| `/admin/*` | ADMIN |
| `/security/*` | SECURITY |
| `/reports/*` | WARDEN, ADMIN |
| `/notifications` | any signed-in user (own alerts only) |

## Gate scanning flow (module 7)
1. Guard opens `/security/dashboard`, presses *Start camera* (browser asks permission) - or pastes a token / uploads an image
   (server decodes it with ZXing).
2. `scanner.js` POSTs the token to `/security/validate`. The server returns student details, outpass details, the permitted
   window, campus status and whether the next action is OUT or IN - or INVALID with the reason.
3. The guard presses *Record OUT/IN*. `/security/record` re-validates in a transaction and inserts the `gate_logs` row
   with event type, student, outpass, time and the guard's id. Rejected scans are written to the audit log.

## Parent verification (module 4/5)
The student enters a parent/guardian phone number on the outpass form (it must differ from the student's own number).
On the warden's review page the number is a tap-to-call link. After phoning the parent the warden records who they
spoke to (*Mark parent verified*). `OutpassService.approve` refuses to approve until that is done (older requests
without a number are exempt). If the parent does not agree, the warden rejects with a reason.

## Forgot password
Login pages link to `/forgot/<role>`. There is no e-mail reset: the request becomes an in-app alert for every active
admin (one per account per day, rate limited). The admin verifies the person and uses Admin > Accounts > Reset.
Admin passwords are reset from the server (see the setup guide).
