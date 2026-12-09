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
