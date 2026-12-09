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
