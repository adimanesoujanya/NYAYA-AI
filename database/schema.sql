-- ============================================================================
-- NYAYA AI - Complete MySQL 8.0 Database Schema
-- Database: nyaya_ai_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS nyaya_ai_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE nyaya_ai_db;

-- 1. roles: Stores authorization roles (ROLE_USER, ROLE_ADMIN)
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. users: Stores registered citizens and administrators (BCrypt password hashes only)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    city VARCHAR(120),
    role_id BIGINT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_users_email (email),
    INDEX idx_users_role (role_id)
) ENGINE=InnoDB;

-- 3. chat_sessions: Stores AI legal consultation threads per user
CREATE TABLE IF NOT EXISTS chat_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_sessions_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,
    INDEX idx_chat_sessions_user (user_id, updated_at DESC)
) ENGINE=InnoDB;

-- 4. chat_messages: Stores individual user prompts, AI answers, and statutory citations
CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    sender_type VARCHAR(20) NOT NULL,
    message_text TEXT NOT NULL,
    citations_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_messages_session FOREIGN KEY (session_id) REFERENCES chat_sessions(id)
        ON DELETE CASCADE,
    INDEX idx_chat_messages_session (session_id, created_at ASC)
) ENGINE=InnoDB;

-- 5. legal_documents: Verified Indian legal rights & statutory knowledge-base records
CREATE TABLE IF NOT EXISTS legal_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category VARCHAR(80) NOT NULL,
    title VARCHAR(200) NOT NULL,
    statute_name VARCHAR(200) NOT NULL,
    section_ref VARCHAR(120),
    summary TEXT NOT NULL,
    content LONGTEXT NOT NULL,
    source_url VARCHAR(500) NOT NULL,
    helpline VARCHAR(150),
    verification_status VARCHAR(30) NOT NULL DEFAULT 'VERIFIED',
    last_verified_at DATE,
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_legal_docs_admin FOREIGN KEY (created_by) REFERENCES users(id)
        ON DELETE SET NULL,
    INDEX idx_legal_docs_category (category),
    INDEX idx_legal_docs_status (verification_status)
) ENGINE=InnoDB;

-- 6. uploaded_documents: Metadata for user-uploaded PDFs stored securely outside web root
CREATE TABLE IF NOT EXISTS uploaded_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL UNIQUE,
    storage_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    upload_status VARCHAR(30) NOT NULL DEFAULT 'UPLOADED',
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_uploaded_docs_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,
    INDEX idx_uploaded_docs_user (user_id, uploaded_at DESC)
) ENGINE=InnoDB;

-- 7. document_analysis: Structured AI clause breakdown & summary per uploaded PDF
CREATE TABLE IF NOT EXISTS document_analysis (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL UNIQUE,
    summary_text TEXT NOT NULL,
    clauses_json LONGTEXT,
    key_dates_json TEXT,
    risk_level VARCHAR(30) NOT NULL DEFAULT 'MEDIUM',
    analyzed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_doc_analysis_document FOREIGN KEY (document_id) REFERENCES uploaded_documents(id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- 8. complaints: User-generated formal Indian complaint drafts & history
CREATE TABLE IF NOT EXISTS complaints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    category VARCHAR(80) NOT NULL,
    respondent_name VARCHAR(200) NOT NULL,
    incident_date DATE NULL,
    incident_description TEXT NOT NULL,
    relief_sought VARCHAR(500),
    generated_draft LONGTEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaints_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,
    INDEX idx_complaints_user (user_id, created_at DESC)
) ENGINE=InnoDB;

-- 9. feedback: Citizen feedback on legal answers, summaries, and platform usability
CREATE TABLE IF NOT EXISTS feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    rating INT NOT NULL,
    category VARCHAR(80) NOT NULL,
    comments TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE SET NULL,
    INDEX idx_feedback_created (created_at DESC)
) ENGINE=InnoDB;

-- 10. admin_activity: Audit trail of administrative actions on users & knowledge base
CREATE TABLE IF NOT EXISTS admin_activity (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_user_id BIGINT NOT NULL,
    action_type VARCHAR(80) NOT NULL,
    target_entity VARCHAR(80) NOT NULL,
    target_id BIGINT NULL,
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_admin_activity_user FOREIGN KEY (admin_user_id) REFERENCES users(id)
        ON DELETE CASCADE,
    INDEX idx_admin_activity_admin (admin_user_id, created_at DESC)
) ENGINE=InnoDB;

-- Seed Core Roles
INSERT IGNORE INTO roles (name, description) VALUES
  ('ROLE_USER', 'Standard citizen user with access to AI chat, document analyzer, rights, and complaints'),
  ('ROLE_ADMIN', 'Administrator with access to user management, legal knowledge verification, and platform stats');
