# UI changes - Adhi Outpass

- Navy header with house logo, "Adhi Outpass" title and tagline; home page with hostel-building hero, feature icons and
  coloured role tiles (Student, Warden, Security, Administrator), as in the supplied reference design.
- `assets/images/hostel-building.jpg` is cropped from the supplied reference image (low resolution; replace it with a
  higher-resolution photo of the same name for a sharper hero). College logo kept in the footer.
- Light theme (white, light grey, blue, subtle gold) applied to login pages, dashboards, tables, forms, alerts and footer.

## Code changes requested
- `QrService.java` line 37: `hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);`
- Administrators can only create student accounts (`AdminServlet`, `admin/users.jsp`, `admin/user-new.jsp`).
  Warden and security accounts can no longer be created from the UI; existing ones can still be activated, deactivated
  and have their passwords reset.

## Admin account creation
The administrator screens create student logins only (Admin > Accounts > Add student); `AdminServlet` ignores any other
account type on creation. Wardens and security staff are not created from the UI. Student self-registration (`/register`) is unchanged.

## Latest changes
- Navbar: white bar, college emblem (`adhi-emblem.jpg`) to the left of a bold dark-blue "Adhi Outpass"; the tagline was removed.
- Home page: "QR-Based Hostel Outpass Management System" under the title; role "Administrator" is now "Admin"; the "create your account" link was removed.
- Self-registration is disabled (`/register` redirects to login). Only the admin creates student logins.
- Login pages: "Forgot password?" link with a key icon -> `/forgot/<role>` (request goes to the admin as an alert).
- Parent verification: parent/guardian number on the outpass form; the warden calls, records the call, then approves. Needs `database/migration_parent_verification.sql` on existing databases.
- "How it works" now has five steps including parent verification.
