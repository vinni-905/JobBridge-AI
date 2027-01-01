CREATE TABLE jobs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    company_name VARCHAR(255) NOT NULL,
    location VARCHAR(255) DEFAULT NULL,
    work_type VARCHAR(255) DEFAULT NULL,
    employment_type VARCHAR(255) DEFAULT NULL,
    experience_level VARCHAR(255) DEFAULT NULL,
    salary_min DECIMAL(38,2) DEFAULT NULL,
    salary_max DECIMAL(38,2) DEFAULT NULL,
    description TEXT,
    required_skills TEXT,
    source_name VARCHAR(255) DEFAULT NULL,
    source_url VARCHAR(1000) NOT NULL,
    posted_date DATE DEFAULT NULL,
    discovered_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    last_verified_at TIMESTAMP NULL DEFAULT NULL,
    status VARCHAR(255) DEFAULT NULL,
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY unique_source_url (source_url(255)),
    KEY idx_job_title (title),
    KEY idx_job_location (location),
    KEY idx_job_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN','USER') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE saved_jobs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_id BIGINT NOT NULL,
    saved_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_saved_job_user_job (user_id, job_id),
    KEY idx_saved_jobs_job_id (job_id),
    CONSTRAINT fk_saved_job_user
        FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_saved_job
        FOREIGN KEY (job_id) REFERENCES jobs (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_id BIGINT NOT NULL,
    status VARCHAR(255) NOT NULL,
    applied_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    notes TEXT,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_application_user_job (user_id, job_id),
    KEY idx_applications_job_id (job_id),
    CONSTRAINT fk_application_user
        FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_application_job
        FOREIGN KEY (job_id) REFERENCES jobs (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;