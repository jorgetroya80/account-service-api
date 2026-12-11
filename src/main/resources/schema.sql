CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    lastname VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS payrolls (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    period_year INT NOT NULL,
    period_month INT NOT NULL,
    salary_cents BIGINT NOT NULL,
    CONSTRAINT fk_payrolls_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uq_payrolls_user_period UNIQUE (user_id, period_year, period_month),
    CONSTRAINT ck_payrolls_salary_non_negative CHECK (salary_cents >= 0)
);

CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

MERGE INTO roles (name) KEY (name) VALUES ('ROLE_ADMINISTRATOR');
MERGE INTO roles (name) KEY (name) VALUES ('ROLE_ACCOUNTANT');
MERGE INTO roles (name) KEY (name) VALUES ('ROLE_USER');

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

-- Migration for users created before roles existed. Runs on every startup; a no-op once done.
-- 1. No administrator yet: the earliest roleless user becomes ROLE_ADMINISTRATOR.
INSERT INTO user_roles (user_id, role_id)
SELECT MIN(u.id), (SELECT id FROM roles WHERE name = 'ROLE_ADMINISTRATOR')
FROM users u
WHERE NOT EXISTS (
        SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
        WHERE r.name = 'ROLE_ADMINISTRATOR')
  AND NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id)
HAVING COUNT(*) > 0;

-- 2. Every remaining roleless user becomes ROLE_USER.
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, (SELECT id FROM roles WHERE name = 'ROLE_USER')
FROM users u
WHERE NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id);

-- Stage 6: auditor role, login lock state, persistent security events.
MERGE INTO roles (name) KEY (name) VALUES ('ROLE_AUDITOR');

ALTER TABLE users ADD COLUMN IF NOT EXISTS failed_attempts INT DEFAULT 0 NOT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS locked BOOLEAN DEFAULT FALSE NOT NULL;

CREATE TABLE IF NOT EXISTS security_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_date TIMESTAMP WITH TIME ZONE NOT NULL,
    action VARCHAR(32) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    target VARCHAR(512) NOT NULL,
    path VARCHAR(255) NOT NULL
);
