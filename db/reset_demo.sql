-- Resets Proof to a clean demo state. Run this whole file in MySQL Workbench before every demo.
-- It drops proof_db and recreates it from schema + seed.
DROP DATABASE IF EXISTS proof_db;

-- Proof: "Try before you hire."  Database schema (MySQL 8)
-- INFO5100 Final Project - Shirabthinath Shivaji (NUID 003106986)
--
-- Hierarchy:  Enterprise -> Organization -> User
-- Platform Admin is ecosystem-level, so users.organization_id is NULL for that role.
--
-- Work requests are the messages that move between users:
--   VERIFICATION  Student        -> Campus Admin     (inside Campus Talent Network)
--   POSTING       Business Owner -> Platform Admin   (project approval)
--   PITCH         Student        -> Business Owner   (crosses enterprises)
--   HIRE          Business Owner -> Student          (crosses enterprises)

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
    role             ENUM('PLATFORM_ADMIN', 'CAMPUS_ADMIN', 'BUSINESS_OWNER', 'STUDENT') NOT NULL,
    organization_id  INT NULL,                         -- NULL only for PLATFORM_ADMIN
    verified         BOOLEAN NOT NULL DEFAULT FALSE,   -- students become TRUE after Campus Admin approval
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
    type         ENUM('VERIFICATION', 'POSTING', 'PITCH', 'HIRE') NOT NULL,
    sender_id    INT NOT NULL,
    receiver_id  INT NOT NULL,                         -- the receiver's work queue = rows where receiver_id = me
    project_id   INT NULL,                             -- NULL for VERIFICATION
    message      TEXT NULL,
    link         VARCHAR(255) NULL,                    -- deck or prototype URL on a PITCH
    amount       DECIMAL(10,2) NULL,                   -- agreed amount on a HIRE
    rating       TINYINT NULL,                         -- 1-5, set when a HIRE is completed
    status       ENUM('PENDING', 'APPROVED', 'REJECTED', 'ACCEPTED', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at  TIMESTAMP NULL,
    -- one posting per project, one pitch per student per project, one hire per project
    UNIQUE KEY uq_request (project_id, sender_id, type),
    CONSTRAINT chk_rating CHECK (rating IS NULL OR rating BETWEEN 1 AND 5),
    CONSTRAINT fk_wr_sender   FOREIGN KEY (sender_id)   REFERENCES users (id)    ON DELETE CASCADE,
    CONSTRAINT fk_wr_receiver FOREIGN KEY (receiver_id) REFERENCES users (id)    ON DELETE CASCADE,
    CONSTRAINT fk_wr_project  FOREIGN KEY (project_id)  REFERENCES projects (id) ON DELETE CASCADE
);

-- Demo data for Proof. Every demo account uses the password:  Proof@123
-- (stored as SHA-256 hash: aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4)

USE proof_db;

INSERT INTO enterprises (id, name, type) VALUES
    (1, 'Small Business Network', 'BUSINESS'),
    (2, 'Campus Talent Network',  'CAMPUS');

INSERT INTO organizations (id, name, enterprise_id) VALUES
    (1, 'Local Business Owners', 1),
    (2, 'Verification Office',   2),
    (3, 'Student Developers',    2);

-- Platform admin has no organization (ecosystem level).
INSERT INTO users (id, username, password_hash, full_name, email, role, organization_id, verified) VALUES
    (1, 'platform_admin', 'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Priya Platform',  'platform@proof.app',        'PLATFORM_ADMIN', NULL, TRUE),
    (2, 'campus_admin',   'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Carlos Campus',   'carlos@campus.edu',         'CAMPUS_ADMIN',   2,    TRUE),
    (3, 'owner_maria',    'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Maria Bakery',    'maria@mariasbakery.com',    'BUSINESS_OWNER', 1,    TRUE),
    (4, 'owner_dev',      'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Dev Fitness',     'dev@devfitness.com',        'BUSINESS_OWNER', 1,    TRUE),
    (5, 'student_ava',    'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Ava Chen',        'ava.chen@campus.edu',       'STUDENT',        3,    TRUE),
    (6, 'student_noah',   'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Noah Patel',      'noah.patel@campus.edu',     'STUDENT',        3,    TRUE),
    (7, 'student_lena',   'aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4', 'Lena Garcia',     'lena.garcia@campus.edu',    'STUDENT',        3,    FALSE);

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

-- VERIFICATION request (Student -> Campus Admin); Lena is still unverified
INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, status) VALUES
    ('VERIFICATION', 7, 2, NULL, 'Please verify me. My student ID is 0042.', 'PENDING');

-- PITCH requests (Student -> Owner), crossing enterprises
INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, link, status) VALUES
    ('PITCH', 5, 3, 1, 'I built a clickable prototype of an ordering page.', 'https://example.com/ava-bakery-prototype', 'PENDING'),
    ('PITCH', 6, 3, 1, 'Here is my deck with a simple ordering flow.',       'https://example.com/noah-bakery-deck',      'PENDING'),
    ('PITCH', 5, 4, 2, 'Prototype of the class booking screens.',            'https://example.com/ava-booking-prototype', 'PENDING'),
    ('PITCH', 6, 4, 4, 'Newsletter mockups attached.',                       'https://example.com/noah-newsletter',       'ACCEPTED');

-- HIRE request (Owner -> Student), crossing enterprises: Dev hired Noah for the newsletter
INSERT INTO work_requests (type, sender_id, receiver_id, project_id, message, amount, status) VALUES
    ('HIRE', 4, 6, 4, 'We would like to hire you for the newsletter template.', 400.00, 'ACCEPTED');
