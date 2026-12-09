# Proof - Try before you hire

**Course:** INFO5100 - Application Engineering and Development (Final Project / Lab 10)
**Student:** Shirabthinath Shivaji (NUID 003106986)

Proof is a free marketplace where small businesses see working prototypes from **verified students** before they commit to hiring anyone. Students pitch with a deck or prototype instead of a written proposal, and the owner hires the pitch that fits best.

## The problem

- **Small business owners** cannot afford agencies and cannot tell who will deliver until the money is already spent.
- **Students** need experience to get hired, and hiring to get experience. Their real skills stay hidden behind a resume.

## Why two enterprises are essential

| Enterprise | What it contributes | Why the other cannot replace it |
|---|---|---|
| **Small Business Network** | Real problems, budgets, feedback and ratings | Students cannot invent real client needs |
| **Campus Talent Network** | Verified students and a trusted identity check | Owners cannot verify a stranger online themselves |

## Roles

| Role | Type | Enterprise / Organization | Main actions |
|---|---|---|---|
| Platform Admin | Admin | Ecosystem level | Manage users, approve or reject posted projects |
| Campus Admin | Admin | Campus Talent Network / Verification Office | Approve or reject student verification |
| Business Owner | Normal | Small Business Network / Local Business Owners | Post projects, review pitches, hire, rate |
| Student | Normal | Campus Talent Network / Student Developers | Request verification, browse projects, send pitches, accept offers |

## Work requests

| Type | From -> To | Crosses enterprises? |
|---|---|---|
| VERIFICATION | Student -> Campus Admin | No |
| POSTING | Business Owner -> Platform Admin | No |
| PITCH | Student -> Business Owner | **Yes** |
| HIRE | Business Owner -> Student (accept, complete, rate 1-5) | **Yes** |

A user's work queue is simply the work requests where they are the receiver.

## Data model

Enterprise -> Organization -> User, plus `projects` and `work_requests`. See [`db/init/01_schema.sql`](db/init/01_schema.sql).
Passwords are stored as SHA-256 hashes. Constraints in the schema stop duplicate pitches, ratings outside 1-5 and non-positive budgets.

## Setup

**Requirements:** Docker Desktop, JDK 17+ and Maven (or NetBeans), MySQL Workbench for viewing the data.

1. Start the database (loads the schema and demo data on first start):
   ```bash
   docker compose up -d
   ```
   MySQL listens on **localhost:3307** (database `proof_db`, user `root`, password `proofroot`).
2. Open the project in NetBeans (or run with Maven) and start the app.
3. To reset the demo data at any time, run [`db/reset_demo.sql`](db/reset_demo.sql) in MySQL Workbench.

## Demo logins

All demo accounts use the password **`Proof@123`**.

| Username | Role |
|---|---|
| `platform_admin` | Platform Admin |
| `campus_admin` | Campus Admin |
| `owner_maria`, `owner_dev` | Business Owner |
| `student_ava`, `student_noah` | Student (verified) |
| `student_lena` | Student (waiting for verification) |

## Screenshots

> Added to `docs/screenshots/` as the app is built: every window, and MySQL Workbench views of Create, Read, Update and Delete.

## Future scope: subscriptions

Proof is free in this version. A later version could add:

- a free tier plus a monthly student plan for a higher number of pitches,
- a small per-project posting fee for business owners,
- optional monthly maintenance plans after a project launches,
- escrow-style milestone payments and AI-assisted project briefs.

These are not implemented in this version.
