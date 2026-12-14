# Setup guide

## 1. Install the tools
| Tool | Version | Check |
|---|---|---|
| JDK | 17 (or newer) | `java -version`, `javac -version` |
| Maven | 3.9+ | `mvn -version` (must report your JDK 17) |
| MySQL | 8.0 | `mysql --version` |
| Apache Tomcat | **10.1.x** (Jakarta namespace; Tomcat 9 will NOT work) | `bin/version.sh` |

## 2. Create the database
```
mysql -u root -p < database/schema.sql
```
Create a limited database user: copy `database/create_app_user.sql.template`, put a strong password in your copy, run it
as root. (Using `root` from the app also works for a quick test but is not recommended.)

Optional **demo data** (public passwords, local demo only): `mysql -u root -p < database/sample_data.sql`

### Upgrading an existing database
Created the database before parent verification existed? Run `mysql -u root -p hostel_outpass_db < database/migration_parent_verification.sql`
ONCE (adds parent columns), then deploy the new WAR. Skipping this makes outpass pages fail with "Unknown column parent_phone".

## 3. Configure credentials (nothing is hard-coded)
Choose ONE:

**A. Environment variables** (recommended). Linux/macOS: create `$TOMCAT_HOME/bin/setenv.sh`:
```
export OUTPASS_DB_URL="jdbc:mysql://localhost:3306/hostel_outpass_db?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"
export OUTPASS_DB_USER="outpass_app"
export OUTPASS_DB_PASSWORD="your-password"
```
Windows `bin\setenv.bat`: `set OUTPASS_DB_USER=outpass_app` etc.

**B. Local file**: copy `src/main/resources/outpass.properties.template` to `src/main/resources/outpass.properties`
and edit it (it is git-ignored). Environment variables override the file. Other keys: `gate.early.minutes`,
`overdue.interval.seconds`, `outpass.max.days`, `mail.*`.

## 4. Build and deploy
```
mvn clean package            # runs the unit tests, produces target/outpass.war
cp target/outpass.war $TOMCAT_HOME/webapps/
$TOMCAT_HOME/bin/startup.sh  # Windows: bin\startup.bat
```
Open **http://localhost:8080/outpass/**. Watch `logs/catalina.out` for `[Startup] Hostel Outpass Management System started`
and `[OverdueMonitor] started`.

## 5. First administrator (production-style setup)
Skip this if you loaded the demo data.
1. Before starting Tomcat set `OUTPASS_SETUP_TOKEN` to a long random value (e.g. `openssl rand -hex 24`).
2. Open `http://localhost:8080/outpass/setup`, enter the token and the administrator details.
3. Remove `OUTPASS_SETUP_TOKEN` and restart. `/setup` is also disabled automatically once an administrator exists.

## 6. Eclipse / IntelliJ
**Eclipse (Enterprise Java edition):** File > Import > Maven > *Existing Maven Projects* > select the project folder.
Window > Preferences > Server > Runtime Environments > add *Apache Tomcat v10.1*. Right-click the project > Run As >
*Run on Server*. Add the environment variables in the server's Launch Configuration > Environment tab.
Project facets: Dynamic Web Module 6.0, Java 17.

**IntelliJ IDEA:** File > Open > select `pom.xml` (open as project). Run > Edit Configurations > + Tomcat Server >
Local (Ultimate edition; Community can use the *Smart Tomcat* plugin) > set Tomcat 10.1 home, deployment artifact
`outpass:war exploded`, application context `/outpass`, and the environment variables.

## 7. Testing the QR scanner
Browsers only allow camera access on **secure contexts**:
- Same computer: `http://localhost:8080/outpass/` works.
- Another phone/laptop: you need **HTTPS**. For testing create a self-signed certificate and enable a Tomcat HTTPS connector:
```
keytool -genkeypair -alias tomcat -keyalg RSA -keysize 2048 -validity 365 -keystore tomcat-keystore.p12 -storetype PKCS12
```
`conf/server.xml` (inside `<Service>`):
```xml
<Connector port="8443" protocol="org.apache.coyote.http11.Http11NioProtocol" SSLEnabled="true" maxThreads="150">
  <SSLHostConfig>
    <Certificate certificateKeystoreFile="conf/tomcat-keystore.p12" certificateKeystorePassword="changeit" type="RSA"/>
  </SSLHostConfig>
</Connector>
```
Open `https://<your-pc-ip>:8443/outpass/` on the phone and accept the certificate warning. Then set
`<secure>true</secure>` in the cookie-config of `web.xml` once you only serve HTTPS.
If the camera cannot be used, paste the token into the *Manual token entry* box or upload a QR image. To get a token for
testing, scan the QR code with any phone QR reader: the content is the token.

## 8. Optional e-mail notifications
Set `mail.enabled=true` and `mail.host`, `mail.port`, `mail.user`, `mail.password`, `mail.from`, `mail.starttls`
(file or `OUTPASS_MAIL_*` environment variables). E-mails are sent for approval, rejection and overdue alerts. The code
is implemented but **not tested against a real SMTP server**: test with your provider (e.g. an app password) before relying on it.
In-app notifications work without any configuration.

## 9. Time zone
The application uses the Tomcat JVM clock for all decisions. Start Tomcat with the correct zone
(`-Duser.timezone=Asia/Kolkata` in `CATALINA_OPTS`) and keep MySQL on the same zone.

## 10. Troubleshooting
| Symptom | Likely cause / fix |
|---|---|
| 404 at `/` | The context path is `/outpass` (name of the WAR). |
| `ClassNotFoundException: javax.servlet...` / Jakarta errors | Wrong Tomcat. Use **10.1**, not 9. |
| `jakarta.tags.core` taglib not found | JSTL jars missing from `WEB-INF/lib`; run `mvn clean package` again and redeploy. |
| `Access denied for user` / `Communications link failure` | Wrong DB user/password/URL or MySQL not running. |
| `Public Key Retrieval is not allowed` | Keep `allowPublicKeyRetrieval=true` in the URL (local MySQL 8). |
| Pages say "A database error occurred" | Check `catalina.out` for the SQL error; make sure `schema.sql` was imported. |
| 403 "session expired or the form is invalid" | The session timed out (30 min) or cookies are blocked; reload and retry. |
| Camera button does nothing / blocked | Not HTTPS/localhost, permission denied, or the CDN script is blocked. Use manual entry. |
| Styles missing, scanner library missing | The page loads Bootstrap/html5-qrcode from jsDelivr; needs internet or self-hosted copies. |
| Overdue never triggers | Monitor runs every 60 s; the student must have an OUT record and the return time must have passed. Use *Run check now* on the admin overview. |
| Port 8080 in use | Change the Connector port in `conf/server.xml`. |

## 11. Reset the admin password
There is no self-service reset for admins. With MySQL access: delete the admin row
(`DELETE FROM administrators WHERE username = 'your_admin';`), set `OUTPASS_SETUP_TOKEN`, restart Tomcat, open `/setup`
and create the admin again, then remove the token.
