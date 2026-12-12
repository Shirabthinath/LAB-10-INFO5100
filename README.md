# Proof - Try before you hire

**Course:** INFO5100 - Application Engineering and Development (Final Project / Lab 10)
**Student:** Shirabthinath Shivaji (NUID 003106986)
**Repository:** https://github.com/Shirabthinath/LAB-10-INFO5100

Proof is a free marketplace where small businesses see working prototypes from **verified students** (a college email is checked at sign-up) before they commit to hiring anyone. Students pitch with a deck or prototype instead of a written proposal, and the owner hires the pitch that fits best.

## The problem

- **Small business owners** cannot afford agencies and cannot tell who will deliver until the money is already spent.
- **Students** need experience to get hired, and hiring to get experience. Their real skills stay hidden behind a resume.

## Why two enterprises are essential

| Enterprise | Organization | What it contributes | Why the other cannot replace it |
|---|---|---|---|
| **Small Business Network** | Local Business Owners | Real problems, budgets, feedback and ratings | Students cannot invent real client needs |
| **Campus Talent Network** | Student Developers | Students with a verified college email | Owners cannot check a stranger's student status themselves |

## Roles (4: two normal, two admin)

| Role | Type | Belongs to | What they can do |
|---|---|---|---|
| **Platform Admin** | Admin | Ecosystem level | Manage users (create, read, update, disable, delete). Approve or reject posted projects. See projects by status in a chart |
| **Trust and Safety Admin** | Admin | Ecosystem level (Proof staff) | Work the queue of reports about users: dismiss a report, remove a student's verification, or disable an account. Restore restricted accounts |
| **Business Owner** | Normal | Small Business Network / Local Business Owners | Post, edit and delete own projects. Review pitches, hire a student, complete and rate the work. Report a student |
| **Student** | Normal | Campus Talent Network / Student Developers | Create an account with a college email. Browse approved projects, send a pitch with a link, accept or decline a hire offer, see their rating. Report a business owner |

## Work requests (4 types, 3 cross enterprises)

| Type | From -> To | Crosses enterprises? | Statuses |
|---|---|---|---|
| POSTING | Business Owner -> Platform Admin | No | PENDING, APPROVED, REJECTED |
| PITCH | Student -> Business Owner | **Yes** | PENDING, ACCEPTED, REJECTED |
| HIRE | Business Owner -> Student | **Yes** | PENDING, ACCEPTED, REJECTED, COMPLETED (with a 1-5 rating) |
| REPORT | Business Owner or Student -> Trust and Safety Admin | **Yes** | PENDING, APPROVED (action taken), REJECTED (dismissed) |

A user's work queue is simply the work requests where they are the receiver.

### How a project moves

```
Owner posts            Platform Admin approves        Student sends PITCH         Owner HIRES
 POSTING (PENDING) ->  project APPROVED (visible)  ->  pitch PENDING            ->  pitch ACCEPTED, HIRE PENDING, project HIRED
                                                                                      |
                              Student declines: HIRE and pitch REJECTED, project APPROVED again   <-+
                              Student accepts:  HIRE ACCEPTED, the other pending pitches REJECTED
                                                                                      |
                                            Owner completes and rates (1-5): HIRE COMPLETED, project COMPLETED
```

### Rules the app enforces

- A student's college email is checked at sign-up and verifies them at once. An unverified student can browse but cannot pitch.
- One pitch per student per project. One report per person about a given user. No self-reports and no reports about admins.
- A project can be edited only while it is PENDING or REJECTED (an edit sends it back for approval), and deleted until it is hired.
- Budgets and agreed amounts must be above zero (two decimals, up to 1,000,000). Ratings are 1 to 5.
- The last active admin of each kind cannot be disabled, deleted or changed to another role. Nobody can disable, delete or demote themselves.
- Passwords need 8 or more characters with a letter and a digit, and are stored as SHA-256 hashes.
- Every database change that touches more than one table (hire, accept, complete, report action) runs in one transaction with row locks, so two people cannot hire or accept the same thing at once.

## Diagrams

| Diagram | File |
|---|---|
| Class diagram | [`docs/class-diagram.png`](docs/class-diagram.png) ([svg](docs/class-diagram.svg)) |
| Use case diagram | [`docs/use-case-diagram.png`](docs/use-case-diagram.png) ([svg](docs/use-case-diagram.svg)) |
| Database (ER) diagram | [`docs/er-diagram.png`](docs/er-diagram.png) ([svg](docs/er-diagram.svg)) |

The sources are in [`docs/diagram-sources/`](docs/diagram-sources/).

![Use case diagram](docs/use-case-diagram.png)

![Class diagram](docs/class-diagram.png)

![ER diagram](docs/er-diagram.png)

## Data model

Enterprise -> Organization -> User, plus `projects` and `work_requests`. See [`db/init/01_schema.sql`](db/init/01_schema.sql). Constraints in the schema stop duplicate pitches, duplicate reports, ratings outside 1-5 and non-positive budgets. Both admins are ecosystem-level, so their `organization_id` is NULL.

**Student verification.** A student is verified automatically when the email entered at registration passes the college-email check (`proof.util.CollegeEmail`: a `.edu` domain, or `.edu.xx` / `.ac.xx`). This proves the person has a college mailbox, not that they are still enrolled, so the Trust and Safety Admin can remove a student's verification after a report.

## Setup

**Requirements:** Docker Desktop, JDK 11 or newer and Maven (or NetBeans), MySQL Workbench for viewing the data.

1. Start the database (loads the schema and demo data on first start):
   ```bash
   docker compose up -d
   ```
   MySQL listens on **localhost:3307** (database `proof_db`, user `root`, password `proofroot`).
2. Run the tests (the service tests use the running database and are skipped if it is not up):
   ```bash
   mvn test
   ```
   In NetBeans: open the folder as a Maven project, then right-click the project and choose **Test**. There are 89 tests: input rules, college email check, password hashing, role factory, login, user management, the whole project -> pitch -> hire -> rate flow, and the report rules.
3. Start the app: run `proof.Main` (in NetBeans: right-click `Main.java` and choose **Run File**), or `mvn compile exec:java -Dexec.mainClass=proof.Main`.
4. To reset the demo data at any time (do this before each demo), run [`db/reset_demo.sql`](db/reset_demo.sql) in MySQL Workbench.

## Code structure

Layers: **ui -> service -> dao -> DatabaseConnector -> MySQL**. Screens never contain SQL, and DAOs never contain business rules.

| Package | Responsibility |
|---|---|
| `proof.db` | `DatabaseConnector` - Singleton that opens JDBC connections and runs read and transaction helpers (commit, or roll back on any failure) |
| `proof.role` | `Role` base class, four role subclasses, `RoleType` enum, `RoleFactory` (Factory pattern). Each role decides its own menu |
| `proof.model` | Plain beans: `User`, `Organization`, `Project`, `WorkRequest` and the status/type enums |
| `proof.dao` | `UserDAO`, `OrganizationDAO`, `ProjectDAO`, `WorkRequestDAO` - all SQL, always with `PreparedStatement` |
| `proof.service` | The rules: `AuthService`, `UserService`, `ProjectService`, `PitchService`, `ReportService`, plus `Validation` and `Access`. Problems are thrown as `BusinessRuleException` with a message written for the user |
| `proof.util` | `PasswordHasher` (SHA-256), `CollegeEmail` |
| `proof.ui` | `LoginFrame`, `MainFrame` (top menu built from the user's `Role`), one `Page` per screen, dialogs built on `FormDialog`, and `Theme` (colours, fonts, one-line styling of any form) |

## Screens

| Role | Menu items |
|---|---|
| Everyone | Log in, Create an account (dialog), demo-user buttons |
| Platform Admin | Manage Users, Approve Projects |
| Trust and Safety Admin | Reports, Restricted Accounts |
| Business Owner | My Projects, Review Pitches, Complete and Rate |
| Student | Browse Projects, My Pitches and Offers |

Each screen shows a friendly message for a broken rule or a database that is down; nothing prints a stack trace to the user.

## Look and feel

One style throughout: cream background, navy brand panel, orange accent, rounded cards and pill-shaped status chips. `proof.ui.Theme` holds the colours and fonts, and `Theme.apply(this)` styles every button, text field, combo box, table and scroll pane of a form with one call. Headlines use the open-source font Bricolage Grotesque (SIL Open Font License, see `src/main/resources/fonts/OFL.txt`).

## Demo logins

All demo accounts use the password **`Proof@123`**. The login window also has one-click buttons for the four roles.

| Username | Role |
|---|---|
| `platform_admin` | Platform Admin |
| `safety_admin` | Trust and Safety Admin |
| `owner_maria`, `owner_dev` | Business Owner |
| `student_ava`, `student_noah`, `student_lena` | Student (verified) |
| `student_omar` | Student (verification removed by Trust and Safety, report #11) |

The demo data has five projects covering every status (one pending, approved ones with pitches, one hired, one completed with a 5-star rating), and three reports (one pending, one acted on, one dismissed).

## Presentation

The final presentation (16 slides, with speaker notes) is in [`docs/Proof Final Presentation.pptx`](docs/Proof%20Final%20Presentation.pptx). It covers the problem, why both enterprises are essential, roles, work requests, the use case and class diagrams, the data model, screenshots of every role, the CRUD proof in MySQL Workbench, the live demo plan and future scope.

## Project guide

A hands-on walkthrough with screenshots is in [`docs/Proof Project Guide.pdf`](docs/Proof%20Project%20Guide.pdf) (35 pages). It covers setup, a ten-stop tour of every role, the same actions seen in MySQL Workbench with SQL, and how the code and data model fit together.

## Screenshots

See [`docs/screenshots/`](docs/screenshots/README.md): every window of the app, plus MySQL Workbench views of Create, Read, Update and Delete.

## Future scope: subscriptions

Proof is free in this version. A later version could add:

- a free tier plus a monthly student plan for a higher number of pitches,
- a small per-project posting fee for business owners,
- optional monthly maintenance plans after a project launches,
- escrow-style milestone payments and AI-assisted project briefs.

These are not implemented in this version.
