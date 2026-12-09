-- ==============================================================================
-- Rescue Bridge MySQL 8 Database Schema
-- Intelligent Community Assistance & Emergency Response Coordination Platform
-- ==============================================================================

CREATE DATABASE IF NOT EXISTS lifesync_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE lifesync_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    role VARCHAR(20) NOT NULL,
    account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    latitude DOUBLE,
    longitude DOUBLE,
    address VARCHAR(255),
    city VARCHAR(100),
    fcm_token VARCHAR(512),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_role_status (role, account_status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS volunteer_skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS volunteer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    verification_notes VARCHAR(500),
    verified_by_user_id BIGINT,
    verified_at TIMESTAMP NULL,
    government_id_ref VARCHAR(120),
    certification_summary VARCHAR(500),
    vehicle_type VARCHAR(60),
    vehicle_plate VARCHAR(40),
    service_radius_km DOUBLE NOT NULL DEFAULT 15.0,
    reliability_score DOUBLE NOT NULL DEFAULT 75.0,
    total_assigned INT NOT NULL DEFAULT 0,
    total_accepted INT NOT NULL DEFAULT 0,
    total_rejected INT NOT NULL DEFAULT 0,
    total_timed_out INT NOT NULL DEFAULT 0,
    total_completed INT NOT NULL DEFAULT 0,
    average_rating DOUBLE NOT NULL DEFAULT 0.0,
    rating_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vol_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_volunteer_verification (verification_status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS volunteer_profile_skills (
    volunteer_profile_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (volunteer_profile_id, skill_id),
    CONSTRAINT fk_vps_profile FOREIGN KEY (volunteer_profile_id) REFERENCES volunteer_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_vps_skill FOREIGN KEY (skill_id) REFERENCES volunteer_skills(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS volunteer_availabilities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    volunteer_profile_id BIGINT NOT NULL UNIQUE,
    is_available TINYINT(1) NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE_NOW',
    current_latitude DOUBLE,
    current_longitude DOUBLE,
    location_label VARCHAR(255),
    preferred_shift_start VARCHAR(20),
    preferred_shift_end VARCHAR(20),
    notes VARCHAR(255),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vol_avail_profile FOREIGN KEY (volunteer_profile_id) REFERENCES volunteer_profiles(id) ON DELETE CASCADE,
    INDEX idx_vol_avail_flag (is_available, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS emergency_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    default_severity VARCHAR(20) NOT NULL DEFAULT 'HIGH',
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS category_required_skills (
    category_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (category_id, skill_id),
    CONSTRAINT fk_crs_category FOREIGN KEY (category_id) REFERENCES emergency_categories(id) ON DELETE CASCADE,
    CONSTRAINT fk_crs_skill FOREIGN KEY (skill_id) REFERENCES volunteer_skills(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS emergencies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emergency_code VARCHAR(32) NOT NULL UNIQUE,
    reporter_user_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    address VARCHAR(300) NOT NULL,
    area VARCHAR(100),
    image_url LONGTEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'REPORTED',
    possible_duplicate_of_id BIGINT NULL,
    ai_summary VARCHAR(1000),
    assigned_at TIMESTAMP NULL,
    accepted_at TIMESTAMP NULL,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_emg_reporter FOREIGN KEY (reporter_user_id) REFERENCES users(id),
    CONSTRAINT fk_emg_category FOREIGN KEY (category_id) REFERENCES emergency_categories(id),
    INDEX idx_emg_status_created (status, created_at),
    INDEX idx_emg_user (reporter_user_id),
    INDEX idx_emg_category (category_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS emergency_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emergency_id BIGINT NOT NULL,
    actor_user_id BIGINT NULL,
    event_type VARCHAR(60) NOT NULL,
    previous_status VARCHAR(30),
    new_status VARCHAR(30),
    details VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_emg_log_emergency FOREIGN KEY (emergency_id) REFERENCES emergencies(id) ON DELETE CASCADE,
    CONSTRAINT fk_emg_log_actor FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_emg_log_emergency (emergency_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emergency_id BIGINT NOT NULL,
    volunteer_profile_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_number INT NOT NULL DEFAULT 1,
    match_score DOUBLE NOT NULL,
    skill_score DOUBLE NOT NULL,
    proximity_score DOUBLE NOT NULL,
    availability_score DOUBLE NOT NULL,
    reliability_score DOUBLE NOT NULL,
    distance_km DOUBLE NOT NULL,
    match_explanation VARCHAR(1000) NOT NULL,
    rejection_reason VARCHAR(500),
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    responded_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_assign_emergency FOREIGN KEY (emergency_id) REFERENCES emergencies(id) ON DELETE CASCADE,
    CONSTRAINT fk_assign_volunteer FOREIGN KEY (volunteer_profile_id) REFERENCES volunteer_profiles(id) ON DELETE CASCADE,
    INDEX idx_assign_emergency_status (emergency_id, status),
    INDEX idx_assign_volunteer_status (volunteer_profile_id, status),
    INDEX idx_assign_expires (status, expires_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS assignment_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assignment_id BIGINT NULL,
    emergency_id BIGINT NOT NULL,
    volunteer_profile_id BIGINT NOT NULL,
    attempt_number INT NOT NULL,
    action VARCHAR(40) NOT NULL,
    score DOUBLE NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ah_assignment FOREIGN KEY (assignment_id) REFERENCES assignments(id) ON DELETE SET NULL,
    CONSTRAINT fk_ah_emergency FOREIGN KEY (emergency_id) REFERENCES emergencies(id) ON DELETE CASCADE,
    CONSTRAINT fk_ah_volunteer FOREIGN KEY (volunteer_profile_id) REFERENCES volunteer_profiles(id) ON DELETE CASCADE,
    INDEX idx_assign_hist_emergency (emergency_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS blood_donor_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    blood_group VARCHAR(15) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100),
    available TINYINT(1) NOT NULL DEFAULT 1,
    contact_consent TINYINT(1) NOT NULL DEFAULT 0,
    last_donation_date DATE NULL,
    disclaimer_acknowledged TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_donor_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_donor_blood_avail (blood_group, available)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS blood_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requester_user_id BIGINT NOT NULL,
    donor_profile_id BIGINT NULL,
    blood_group VARCHAR(15) NOT NULL,
    units_needed INT NOT NULL DEFAULT 1,
    urgency VARCHAR(20) NOT NULL DEFAULT 'HIGH',
    hospital_name VARCHAR(200) NOT NULL,
    address VARCHAR(300) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    notes VARCHAR(1000),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    contact_disclosed TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_blood_req_requester FOREIGN KEY (requester_user_id) REFERENCES users(id),
    CONSTRAINT fk_blood_req_donor FOREIGN KEY (donor_profile_id) REFERENCES blood_donor_profiles(id) ON DELETE SET NULL,
    INDEX idx_blood_req_status (status, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS transport_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_code VARCHAR(32) NOT NULL UNIQUE,
    requester_user_id BIGINT NOT NULL,
    assigned_volunteer_id BIGINT NULL,
    pickup_address VARCHAR(300) NOT NULL,
    pickup_lat DOUBLE NOT NULL,
    pickup_lng DOUBLE NOT NULL,
    destination_address VARCHAR(300) NOT NULL,
    destination_lat DOUBLE NOT NULL,
    destination_lng DOUBLE NOT NULL,
    transport_requirement VARCHAR(40) NOT NULL DEFAULT 'STANDARD_CAR',
    passenger_count INT NOT NULL DEFAULT 1,
    additional_notes VARCHAR(1000),
    estimated_distance_km DOUBLE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_transport_requester FOREIGN KEY (requester_user_id) REFERENCES users(id),
    CONSTRAINT fk_transport_volunteer FOREIGN KEY (assigned_volunteer_id) REFERENCES volunteer_profiles(id) ON DELETE SET NULL,
    INDEX idx_transport_status (status, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(600) NOT NULL,
    type VARCHAR(40) NOT NULL,
    reference_type VARCHAR(40),
    reference_id BIGINT,
    action_url VARCHAR(255),
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notif_user_read (user_id, is_read, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS feedbacks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emergency_id BIGINT NOT NULL,
    submitted_by_user_id BIGINT NOT NULL,
    volunteer_user_id BIGINT NULL,
    rating INT NOT NULL,
    comment VARCHAR(1000),
    response_helpful TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_emg FOREIGN KEY (emergency_id) REFERENCES emergencies(id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_submitter FOREIGN KEY (submitted_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_feedback_volunteer FOREIGN KEY (volunteer_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_feedback_emergency (emergency_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT NULL,
    actor_email VARCHAR(180),
    actor_role VARCHAR(30),
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(60),
    target_id BIGINT NULL,
    details VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_actor (actor_user_id)
) ENGINE=InnoDB;
