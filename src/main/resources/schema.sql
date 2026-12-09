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
