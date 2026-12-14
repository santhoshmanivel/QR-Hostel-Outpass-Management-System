# QR Code-Based Digital Hostel Outpass Management System

Final-year project: *Design and Development of a QR Code-Based Digital Hostel Outpass Management System
with Entry/Exit Tracking and Overdue Return Alerts.*

Java 17 · Jakarta Servlets 6 / JSP + JSTL · JDBC (HikariCP) · MySQL 8 · ZXing · Bootstrap 5 · Tomcat 10.1 · Maven

## What it does
1. The admin creates student logins (no self-registration). The student submits an outpass request with a parent/guardian phone number.
2. The warden **calls the parent and marks the parent verified**, then approves (or rejects with a reason). Approval generates a random QR token.
3. Student shows the QR code; **security staff scan it with a phone/laptop camera**.
4. The server validates the token against the database and records **OUT**; scanning again records **IN**.
5. A scheduled job flags students who are outside past their return time as **OVERDUE** and raises one alert
   (student, wardens, administrators, security) - resolved automatically when the IN is recorded.
6. Reports, gate history and an audit log are available to authorised roles.

## Upgrading an existing database (parent verification)
If you already created `hostel_outpass_db`, run `database/migration_parent_verification.sql` ONCE before deploying this version
(it adds the parent columns to `outpass_applications`). New installs just use `schema.sql`.

## Quick start
```
mysql -u root -p < database/schema.sql                 # creates hostel_outpass_db
mysql -u root -p < database/sample_data.sql            # OPTIONAL demo accounts (local demo only)
# create the app DB user from database/create_app_user.sql.template, then:
export OUTPASS_DB_USER=outpass_app OUTPASS_DB_PASSWORD='...'
mvn clean package
cp target/outpass.war $TOMCAT_HOME/webapps/            # Tomcat 10.1
# open http://localhost:8080/outpass/
```
Full instructions: `docs/setup_guide.md`.

## Demo accounts (only if you loaded `database/sample_data.sql`)
| Role | Login | Password |
|---|---|---|
| Administrator | `demo_admin` | `DemoAdmin@123` |
| Warden | `demo_warden` | `DemoWarden@123` |
| Security | `demo_security` | `DemoSecurity@123` |
| Student | `21CS001` / `21CS002` | `DemoStudent@123` |

These passwords are public. **Never load the demo data in a real deployment.** For a real system skip the sample
data and create the first administrator with the one-time `/setup` page (needs `OUTPASS_SETUP_TOKEN`).

## Documentation
- `docs/ui_changes.md` - UI redesign notes and image credits/usage
- `docs/project_overview.md` - architecture, database design, security design
- `docs/module_documentation.md` - the 10 modules, URLs, classes
- `docs/setup_guide.md` - install, run, HTTPS for the camera, email, troubleshooting
- `docs/testing.md` - test plan, automated tests, **what was and was not verified**

## Verification status (honest summary)
The project was written in an environment with no Maven, no network and no MySQL/Tomcat. Therefore:
- Java sources were compiled with the JDK compiler **against hand-written stubs** of the servlet/ZXing/Hikari/mail
  APIs: no compile errors. A real `mvn clean package` has **not** been run.
- 36 unit tests of the business rules (gate rules, validation, password hashing, tokens, JSON, throttling) were run with a
  minimal stand-in test runner and passed. They have not been run under JUnit/Surefire.
- SQL, JSP pages, the camera scanner, the QR round trip, scheduler and the full workflow have **not** been executed
  against a real MySQL/Tomcat/browser. Follow `docs/testing.md` to run them; expect to fix small issues.
