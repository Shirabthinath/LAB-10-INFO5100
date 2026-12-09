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
