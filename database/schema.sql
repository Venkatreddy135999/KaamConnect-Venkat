-- =====================================================================
-- KaamConnect MySQL 8 Database Schema
-- "Every Work. The Right Worker."
-- =====================================================================

CREATE DATABASE IF NOT EXISTS kaamconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE kaamconnect;

CREATE TABLE IF NOT EXISTS users (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name   VARCHAR(120) NOT NULL,
    email       VARCHAR(150) NOT NULL UNIQUE,
    phone       VARCHAR(20)  NOT NULL,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    city        VARCHAR(80),
    active      TINYINT(1)   NOT NULL DEFAULT 1,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS service_categories (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_name     VARCHAR(80)    NOT NULL UNIQUE,
    description       VARCHAR(320)   NOT NULL,
    image             VARCHAR(255),
    icon_class        VARCHAR(60)    DEFAULT 'bi-tools',
    min_hourly_rate   DECIMAL(10, 2) NOT NULL DEFAULT 150.00,
    max_hourly_rate   DECIMAL(10, 2) NOT NULL DEFAULT 400.00,
    billing_method    VARCHAR(240)   NOT NULL,
    min_booking_hours INT            NOT NULL DEFAULT 1
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS worker_profiles (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id                 BIGINT         NOT NULL UNIQUE,
    category_id             BIGINT         NOT NULL,
    description             VARCHAR(1000)  NOT NULL,
    experience              INT            NOT NULL,
    price                   DECIMAL(10, 2) NOT NULL,
    billing_note            VARCHAR(200),
    location                VARCHAR(120)   NOT NULL,
    profile_image           VARCHAR(255),
    verified                TINYINT(1)     NOT NULL DEFAULT 0,
    available               TINYINT(1)     NOT NULL DEFAULT 1,
    avg_rating              DOUBLE         NOT NULL DEFAULT 0.0,
    review_count            INT            NOT NULL DEFAULT 0,
    completed_jobs_count    INT            NOT NULL DEFAULT 0,
    total_incentives_earned DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_worker_user     FOREIGN KEY (user_id)     REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_worker_category FOREIGN KEY (category_id) REFERENCES service_categories(id),
    INDEX idx_worker_location (location),
    INDEX idx_worker_category (category_id),
    INDEX idx_worker_price (price),
    INDEX idx_worker_verified (verified)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS worker_skills (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    worker_id   BIGINT      NOT NULL,
    skill_name  VARCHAR(80) NOT NULL,
    CONSTRAINT fk_skill_worker FOREIGN KEY (worker_id) REFERENCES worker_profiles(id) ON DELETE CASCADE,
    INDEX idx_skill_name (skill_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS worker_availability (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    worker_id      BIGINT NOT NULL,
    available_date DATE   NOT NULL,
    start_time     TIME   NOT NULL,
    end_time       TIME   NOT NULL,
    CONSTRAINT fk_avail_worker FOREIGN KEY (worker_id) REFERENCES worker_profiles(id) ON DELETE CASCADE,
    INDEX idx_avail_worker_date (worker_id, available_date)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
    id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_code                VARCHAR(32)    NOT NULL UNIQUE,
    customer_id                 BIGINT         NOT NULL,
    worker_id                   BIGINT         NOT NULL,
    service_date                DATE           NOT NULL,
    service_time                TIME           NOT NULL,
    estimated_hours             INT            NOT NULL DEFAULT 1,
    service_address             TEXT           NOT NULL COMMENT 'AES-256-GCM encrypted envelope',
    work_description            TEXT           NOT NULL COMMENT 'AES-256-GCM encrypted envelope',
    hourly_rate                 DECIMAL(10, 2) NOT NULL,
    subtotal_amount             DECIMAL(10, 2) NOT NULL,
    discount_amount             DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    first_user_discount_applied TINYINT(1)     NOT NULL DEFAULT 0,
    total_amount                DECIMAL(10, 2) NOT NULL,
    worker_payout               DECIMAL(10, 2) NOT NULL,
    status                      VARCHAR(24)    NOT NULL DEFAULT 'PENDING',
    encrypted                   TINYINT(1)     NOT NULL DEFAULT 1,
    encryption_key_version      VARCHAR(16)    DEFAULT 'v1',
    encryption_fingerprint      VARCHAR(32),
    cancellation_reason         VARCHAR(400),
    created_at                  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_customer FOREIGN KEY (customer_id) REFERENCES users(id),
    CONSTRAINT fk_booking_worker   FOREIGN KEY (worker_id)   REFERENCES worker_profiles(id),
    INDEX idx_booking_customer (customer_id),
    INDEX idx_booking_worker_date (worker_id, service_date),
    INDEX idx_booking_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS booking_messages (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id        BIGINT      NOT NULL,
    sender_id         BIGINT      NOT NULL,
    encrypted_content TEXT        NOT NULL COMMENT 'AES-256-GCM encrypted message envelope',
    iv_base64         VARCHAR(64) NOT NULL,
    key_version       VARCHAR(16) NOT NULL DEFAULT 'v1',
    sent_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bmsg_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT fk_bmsg_sender  FOREIGN KEY (sender_id)  REFERENCES users(id),
    INDEX idx_bmsg_booking (booking_id, sent_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS worker_incentives (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    worker_id               BIGINT         NOT NULL,
    milestone_number        INT            NOT NULL,
    jobs_completed_at_award INT            NOT NULL,
    bonus_amount            DECIMAL(10, 2) NOT NULL,
    trigger_booking_code    VARCHAR(32),
    status                  VARCHAR(24)    NOT NULL DEFAULT 'CREDITED',
    awarded_at              DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_inc_worker FOREIGN KEY (worker_id) REFERENCES worker_profiles(id) ON DELETE CASCADE,
    CONSTRAINT uk_worker_milestone UNIQUE (worker_id, milestone_number)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reviews (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id  BIGINT   NOT NULL UNIQUE,
    customer_id BIGINT   NOT NULL,
    worker_id   BIGINT   NOT NULL,
    rating      INT      NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     VARCHAR(800),
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_booking  FOREIGN KEY (booking_id)  REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_customer FOREIGN KEY (customer_id) REFERENCES users(id),
    CONSTRAINT fk_review_worker   FOREIGN KEY (worker_id)   REFERENCES worker_profiles(id),
    INDEX idx_review_worker (worker_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payments (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id            BIGINT         NOT NULL UNIQUE,
    amount                DECIMAL(10, 2) NOT NULL,
    payment_method        VARCHAR(30)    NOT NULL,
    payment_status        VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    transaction_reference VARCHAR(64)    NOT NULL UNIQUE,
    paid_at               DATETIME,
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    INDEX idx_payment_status (payment_status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notifications (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    message     VARCHAR(500) NOT NULL,
    link_url    VARCHAR(200),
    is_read     TINYINT(1)   NOT NULL DEFAULT 0,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notif_user_read (user_id, is_read)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS complaints (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id  BIGINT        NOT NULL,
    customer_id BIGINT        NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status      VARCHAR(20)   NOT NULL DEFAULT 'OPEN',
    admin_note  VARCHAR(500),
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaint_booking  FOREIGN KEY (booking_id)  REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT fk_complaint_customer FOREIGN KEY (customer_id) REFERENCES users(id),
    INDEX idx_complaint_status (status)
) ENGINE=InnoDB;
