# Screenshots

Every window of the app, and MySQL Workbench views of Create, Read, Update and Delete. All images were taken from the running application and from the `Proof` Workbench connection (127.0.0.1:3307, database `proof_db`).

## Application windows

| File | What it shows |
|---|---|
| [`01-login.png`](01-login.png) | Login window with the one-click demo buttons |
| [`02-create-account.png`](02-create-account.png) | Create account dialog, with the college-email message showing |
| [`03-admin-manage-users.png`](03-admin-manage-users.png) | Platform Admin - Manage Users |
| [`04-admin-add-user.png`](04-admin-add-user.png) | Platform Admin - Add user dialog |
| [`05-admin-approve-projects.png`](05-admin-approve-projects.png) | Platform Admin - Approve Projects, with a request selected and the status chart |
| [`06-safety-reports.png`](06-safety-reports.png) | Trust and Safety Admin - Reports, a pending report selected |
| [`07-safety-restricted.png`](07-safety-restricted.png) | Trust and Safety Admin - Restricted Accounts |
| [`08-owner-my-projects.png`](08-owner-my-projects.png) | Business Owner - My Projects |
| [`09-owner-review-pitches.png`](09-owner-review-pitches.png) | Business Owner - Review Pitches, a pitch selected |
| [`10-owner-report-dialog.png`](10-owner-report-dialog.png) | Report a user dialog |
| [`11-owner-complete-rate.png`](11-owner-complete-rate.png) | Business Owner - Complete and Rate |
| [`12-student-browse.png`](12-student-browse.png) | Student - Browse Projects, a project selected |
| [`13-student-pitches-offers.png`](13-student-pitches-offers.png) | Student - My Pitches and Offers |
| [`14-student-unverified.png`](14-student-unverified.png) | `student_omar` with the "verification removed" banner |
| [`15-owner-rated-complete.png`](15-owner-rated-complete.png) | Business Owner - Complete and Rate after rating: success banner, COMPLETED status, 5 / 5 |

## MySQL Workbench - Create, Read, Update, Delete

| File | Query |
|---|---|
| [`20-db-create.png`](20-db-create.png) | `INSERT` a student into `users`, then `SELECT` it |
| [`21-db-read-users.png`](21-db-read-users.png) | `SELECT id, username, role, verified, active FROM users;` |
| [`22-db-read-work-requests.png`](22-db-read-work-requests.png) | `SELECT id, type, sender_id, receiver_id, status FROM work_requests;` |
| [`23-db-update.png`](23-db-update.png) | `UPDATE users SET verified = TRUE WHERE username = 'student_omar';` then `SELECT` |
| [`24-db-delete.png`](24-db-delete.png) | `DELETE` the user that was created, then `SELECT` to show it is gone |
