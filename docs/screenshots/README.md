# Screenshots

Take these from the running app and from MySQL Workbench, and save them here as PNG files. Windows tip: `Win + Shift + S`, then paste into Paint and save.

Run `db/reset_demo.sql` first so the data matches the demo script.

## App windows (use the one-click demo buttons on the login window)

| File name | What it shows |
|---|---|
| `01-login.png` | Login window |
| `02-create-account.png` | Create account dialog (with the college-email message showing) |
| `03-admin-manage-users.png` | Platform Admin - Manage Users |
| `04-admin-add-user.png` | Platform Admin - Add user dialog |
| `05-admin-approve-projects.png` | Platform Admin - Approve Projects (with a request selected and the chart) |
| `06-safety-reports.png` | Trust and Safety - Reports (a pending report selected) |
| `07-safety-restricted.png` | Trust and Safety - Restricted Accounts |
| `08-owner-my-projects.png` | Business Owner - My Projects |
| `09-owner-review-pitches.png` | Business Owner - Review Pitches (a pitch selected) |
| `10-owner-report-dialog.png` | Report a user dialog |
| `11-owner-complete-rate.png` | Business Owner - Complete and Rate |
| `12-student-browse.png` | Student - Browse Projects (a project selected) |
| `13-student-pitches-offers.png` | Student - My Pitches and Offers |
| `14-student-unverified.png` | `student_omar` with the "verification removed" banner |

## MySQL Workbench (Create, Read, Update, Delete)

Show the query and the result for each:

| File name | Query |
|---|---|
| `20-db-create.png` | `INSERT` a user or project, then `SELECT` it |
| `21-db-read-users.png` | `SELECT id, username, role, verified, active FROM users;` |
| `22-db-read-work-requests.png` | `SELECT id, type, sender_id, receiver_id, status FROM work_requests;` |
| `23-db-update.png` | `UPDATE users SET verified = TRUE WHERE username = 'student_omar';` then `SELECT` |
| `24-db-delete.png` | `DELETE` the user you created, then `SELECT` to show it is gone |
