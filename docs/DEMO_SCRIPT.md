# Demo script (10 to 15 minutes)

Before you start: run `db/reset_demo.sql` in MySQL Workbench, make sure the `proof-mysql` container is running, and start the app.
All demo passwords are `Proof@123`. The login window has one-click buttons for the four roles.

## 0. The pitch (1 minute) - slides or speaking

Small businesses cannot tell who will deliver until the money is spent. Students cannot get hired without experience. Proof lets the student show a working prototype first; the owner hires the best pitch. Two enterprises: Small Business Network and Campus Talent Network. Show the use case diagram once.

## 1. Create an account (1.5 minutes) - Student sign-up

1. On the login window click **Create an account**.
2. Try a Gmail address as a Student: the app says a college email is needed.
3. Use `your.name@northeastern.edu`, username `demo_student`, password `Proof@123`. The dialog closes and the login window shows "Your account is ready" with the username filled in.
4. Log in as `demo_student`. The header shows **Verified student**. (Created and verified in one step.)

## 2. Platform Admin (2 minutes) - Manage Users and Approve Projects

Log out, click **Platform Admin**.

1. **Manage Users:** the new `demo_student` is in the table. Click **Add User** and create a Business Owner `demo_owner`. Select a user and **Edit**, **Disable**, **Delete** (confirm dialog). Point out you cannot disable or delete yourself.
2. **Approve Projects:** select the pending "Loyalty stamp card" request, read the description, **Approve**. The bar chart updates.

## 3. Business Owner (3 minutes) - POSTING, PITCH review, HIRE

Log out, click **Business Owner** (Maria).

1. **My Projects:** click **Post for approval** with the form empty to show the validation message. Then post "Landing page for the florist" (budget 750). It appears as PENDING. Select a row to edit or delete it.
2. (Log out, log in as Platform Admin, approve the new project, then log back in as Maria. Keep this quick.)
3. **Review Pitches:** pick "Online ordering page for the bakery". Two student pitches with verified status and rating. Select Ava, read the full message, **Open link**. Set the agreed amount and click **Hire selected student**. Project becomes HIRED.

## 4. Student (2 minutes) - PITCH and HIRE answer

Log out, click **Student** (Ava).

1. **Browse Projects:** select the florist project (the owner approved it), type a message and a link, **Send pitch**. The status becomes PENDING.
2. **My Pitches and Offers:** the bakery offer from Maria is waiting. **Accept offer**. Show the rating box (average of completed jobs).

Optionally log in as `student_omar`: the banner says his verification was removed, and **Send pitch** is switched off.

## 5. Complete and rate (1 minute)

Log in as Maria, **Complete and Rate**, select the hired job, rate 4 or 5 with a comment, **Mark complete and rate**. Status becomes COMPLETED. Ava's rating now includes it.

## 6. Trust and Safety (2.5 minutes) - REPORT work requests

1. As Maria on **Review Pitches**, select a pitch and click **Report student**. Choose a reason, add details, **Send report**. (Pick Noah's pitch: Maria has already reported Lena in the demo data.)
2. Log in as **Trust and Safety**. **Reports** shows the queue (the new report plus three seeded ones). Select the new pending report. Choose **Remove student verification**, add a note, **Take action**. (Or **Dismiss report**.)
3. **Restricted Accounts:** the student appears with the report and what was done. **Restore account** brings them back.

## 7. Database and code (2 minutes)

1. In MySQL Workbench run `SELECT * FROM work_requests ORDER BY id;` and point at the four types and the three that cross enterprises.
2. Show a CRUD example: Create (new user), Read (the users table), Update (rating), Delete (the deleted demo user).
3. Show the layers in NetBeans: `ui`, `service`, `dao`, `db`, `role` (Factory) and the Singleton `DatabaseConnector`. Run `mvn test` (89 tests).

## Closing (30 seconds)

Future scope: subscriptions (student plan for more pitches, per-project posting fee for owners, maintenance plans, escrow milestones). The version shown today is free.
