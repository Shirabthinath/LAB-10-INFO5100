-- Resets Proof to a clean demo state. Run this whole file in MySQL Workbench before every demo.
-- It drops proof_db and recreates it from schema + seed.
DROP DATABASE IF EXISTS proof_db;

-- Proof: "Try before you hire."  Database schema (MySQL 8)
-- INFO5100 Final Project - Shirabthinath Shivaji (NUID 003106986)
--
-- Hierarchy:  Enterprise -> Organization -> User
-- Both admins (Platform Admin and Trust and Safety Admin) are ecosystem-level,
-- so users.organization_id is NULL for those two roles.
--
-- Work requests are the messages that move between users:
--   POSTING       Business Owner -> Platform Admin          (project approval)
--   PITCH         Student        -> Business Owner          (crosses enterprises)
--   HIRE          Business Owner -> Student                 (crosses enterprises)
--   REPORT        Owner or Student -> Trust and Safety Admin (about another user; crosses enterprises)

CREATE DATABASE IF NOT EXISTS proof_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE proof_db;

CREATE TABLE IF NOT EXISTS enterprises (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    type        ENUM('BUSINESS', 'CAMPUS') NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS organizations (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    enterprise_id  INT NOT NULL,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_org_name (enterprise_id, name),
    CONSTRAINT fk_org_enterprise FOREIGN KEY (enterprise_id)
        REFERENCES enterprises (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS users (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    username         VARCHAR(50)  NOT NULL UNIQUE,
    password_hash    CHAR(64)     NOT NULL,           -- SHA-256 hex, never the plain password
    full_name        VARCHAR(100) NOT NULL,
    email            VARCHAR(120) NOT NULL UNIQUE,
    role             ENUM('PLATFORM_ADMIN', 'TRUST_SAFETY_ADMIN', 'BUSINESS_OWNER', 'STUDENT') NOT NULL,
    organization_id  INT NULL,                         -- NULL for the two admin roles
    verified         BOOLEAN NOT NULL DEFAULT FALSE,   -- TRUE when the college email passed the check; Trust and Safety can revoke it
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_org FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS projects (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    title        VARCHAR(150) NOT NULL,
    description  TEXT NOT NULL,
    budget       DECIMAL(10,2) NOT NULL,               -- agreed budget between owner and student; the platform takes no fee
    owner_id     INT NOT NULL,
    status       ENUM('PENDING', 'APPROVED', 'REJECTED', 'HIRED', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_budget CHECK (budget > 0),
    CONSTRAINT fk_project_owner FOREIGN KEY (owner_id)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS work_requests (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    type         ENUM('POSTING', 'PITCH', 'HIRE', 'REPORT') NOT NULL,
    sender_id    INT NOT NULL,
    receiver_id  INT NOT NULL,                         -- the receiver's work queue = rows where receiver_id = me
    project_id   INT NULL,                             -- NULL for REPORT
    message      TEXT NULL,
    link         VARCHAR(255) NULL,                    -- deck or prototype URL on a PITCH
    amount       DECIMAL(10,2) NULL,                   -- agreed amount on a HIRE
    rating       TINYINT NULL,                         -- 1-5, set when a HIRE is completed
    subject_user_id INT NULL,                          -- the user being reported (REPORT only)
    resolution   VARCHAR(255) NULL,                    -- REPORT: what Trust and Safety did; HIRE: the owner's comment when rating
    status       ENUM('PENDING', 'APPROVED', 'REJECTED', 'ACCEPTED', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at  TIMESTAMP NULL,
    -- one posting per project, one pitch per student per project, one hire per project
    UNIQUE KEY uq_request (project_id, sender_id, type),
    -- one report per reporter per reported user (rows without a subject never collide)
    UNIQUE KEY uq_report (type, sender_id, subject_user_id),
    CONSTRAINT chk_rating CHECK (rating IS NULL OR rating BETWEEN 1 AND 5),
    CONSTRAINT fk_wr_sender   FOREIGN KEY (sender_id)   REFERENCES users (id)    ON DELETE CASCADE,
    CONSTRAINT fk_wr_receiver FOREIGN KEY (receiver_id) REFERENCES users (id)    ON DELETE CASCADE,
    CONSTRAINT fk_wr_project  FOREIGN KEY (project_id)  REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_wr_subject  FOREIGN KEY (subject_user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- MySQL does not allow CHECK constraints on columns that have ON DELETE CASCADE,
-- so "a REPORT must name a subject" and "you cannot report yourself" are enforced
-- in the Java service layer (ReportService), not here.
-- Status words on a REPORT: PENDING (waiting), APPROVED (action taken), REJECTED (dismissed).

-- Demo data for Proof. Every demo account uses the password:  Proof@123
-- (stored as SHA-256 hash: aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4)

USE proof_db;

INSERT INTO enterprises (id, name, type) VALUES
    (1, 'Small Business Network', 'BUSINESS'),
    (2, 'Campus Talent Network',  'CAMPUS');

INSERT INTO organizations (id, name, enterprise_id) VALUES
    (1, 'Local Business Owners', 1),
    (2, 'Student Developers',    2);

-- Both admins have no organization (ecosystem level).
INSERT INTO users (id, username, password_hash, full_name, email, role, organization_id, verified) VALUES
    (1, 'platform_admin', 'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Priya Platform',  'platform@proof.app',        'PLATFORM_ADMIN',     NULL, TRUE),
    (2, 'safety_admin',   'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Sam Safety',      'sam.safety@proof.app',      'TRUST_SAFETY_ADMIN', NULL, TRUE),
    (3, 'owner_maria',    'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Maria Bakery',    'maria@mariasbakery.com',    'BUSINESS_OWNER',     1,    TRUE),
    (4, 'owner_dev',      'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Dev Fitness',     'dev@devfitness.com',        'BUSINESS_OWNER',     1,    TRUE),
    (5, 'student_ava',    'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Ava Chen',        'ava.chen@campus.edu',       'STUDENT',            2,    TRUE),
    (6, 'student_noah',   'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Noah Patel',      'noah.patel@campus.edu',     'STUDENT',            2,    TRUE),
    (7, 'student_lena',   'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Lena Garcia',     'lena.garcia@campus.edu',    'STUDENT',            2,    TRUE),
    (8, 'student_omar',   'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Omar Haddad',     'omar.haddad@campus.edu',    'STUDENT',            2,    FALSE);

INSERT INTO projects (id, title, description, budget, owner_id, status) VALUES
    (1, 'Online ordering page for the bakery', 'Customers should be able to pick cakes and pickup times without calling.',           1200.00, 3, 'APPROVED'),
    (2, 'Class booking app',                   'Members book and cancel fitness classes from a phone.',                              1800.00, 4, 'APPROVED'),
    (3, 'Loyalty stamp card',                  'A digital stamp card to replace the paper one at the counter.',                       600.00, 3, 'PENDING'),
    (4, 'Email newsletter template',           'A simple template and signup form for monthly specials.',                             400.00, 4, 'HIRED');

-- POSTING requests (Owner -> Platform Admin)
INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, status, resolved_at) VALUES
    ('POSTING', 3, 1, 1, 'Please approve my bakery ordering project.', 'APPROVED', NOW()),
    ('POSTING', 4, 1, 2, 'Please approve the class booking project.',  'APPROVED', NOW()),
    ('POSTING', 3, 1, 3, 'New project for the loyalty card.',          'PENDING',  NULL),
    ('POSTING', 4, 1, 4, 'Newsletter template project.',               'APPROVED', NOW());

-- PITCH requests (Student -> Owner), crossing enterprises
INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, link, status) VALUES
    ('PITCH', 5, 3, 1, 'I built a clickable prototype of an ordering page.', 'https://example.com/ava-bakery-prototype', 'PENDING'),
    ('PITCH', 6, 3, 1, 'Here is my deck with a simple ordering flow.',       'https://example.com/noah-bakery-deck',      'PENDING'),
    ('PITCH', 5, 4, 2, 'Prototype of the class booking screens.',            'https://example.com/ava-booking-prototype', 'PENDING'),
    ('PITCH', 6, 4, 4, 'Newsletter mockups attached.',                       'https://example.com/noah-newsletter',       'ACCEPTED');

-- HIRE request (Owner -> Student), crossing enterprises: Dev hired Noah for the newsletter
INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, amount, status) VALUES
    ('HIRE', 4, 6, 4, 'We would like to hire you for the newsletter template.', 400.00, 'ACCEPTED');

-- REPORT requests (Owner or Student -> Trust and Safety Admin), about another user
--   #10 is waiting for a decision; #11 led to action (Omar's verification was removed); #12 was dismissed.
INSERT INTO work_requests (type, sender_id, receiver_id, project_id, subject_user_id, message, resolution, status, resolved_at) VALUES
    ('REPORT', 3, 2, NULL, 7, 'Spam - Her pitch link opens an unrelated template, not a prototype for my project.',                  NULL,                                                 'PENDING',  NULL),
    ('REPORT', 4, 2, NULL, 8, 'Fake work - This account says it belongs to a current student, but the email is a graduate address.', 'Verification removed',                               'APPROVED', NOW()),
    ('REPORT', 5, 2, NULL, 4, 'Other - Asked me to build extra screens for free.',                                                   'No action: this was a normal scope discussion.',     'REJECTED', NOW());

-- A finished job with a rating, so a student's average rating shows up in Review Pitches.
-- Project 5: Maria hired Ava for a menu redesign, and Ava delivered (HIRE #14 is COMPLETED with rating 5).
INSERT INTO projects (id, title, description, budget, owner_id, status) VALUES
    (5, 'Menu redesign for the bakery', 'Refresh the printed menu so seasonal cakes are easy to find.', 500.00, 3, 'COMPLETED');

INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, status, resolved_at) VALUES
    ('POSTING', 3, 1, 5, 'Please approve the menu redesign project.', 'APPROVED', NOW());

INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, link, status, resolved_at) VALUES
    ('PITCH', 5, 3, 5, 'Two menu layouts, one with photos and one text only.', 'https://example.com/ava-menu-layouts', 'ACCEPTED', NOW());

INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, amount, rating, resolution, status, resolved_at) VALUES
    ('HIRE', 3, 5, 5, 'We would like to hire you for: Menu redesign for the bakery', 500.00, 5,
     'Delivered early and the new menu looks great.', 'COMPLETED', NOW());
