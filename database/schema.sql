-- ============================================================================
-- Online Examination System - MySQL 8.0 Database Schema
-- Safe to run multiple times (idempotent DDL; no destructive DROP statements)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS online_examination_system
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE online_examination_system;

-- ----------------------------------------------------------------------------
-- 1. admins: Administrator accounts (passwords stored as BCrypt hashes)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS admins (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_admins_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. students: Registered student accounts (passwords stored as BCrypt hashes)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS students (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_students_email UNIQUE (email),
    CONSTRAINT uk_students_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. exams: Examination definitions, schedule, marking config, and status
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exams (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT NULL,
    category VARCHAR(100) NOT NULL DEFAULT 'General',
    instructions TEXT NULL,
    duration_minutes INT NOT NULL,
    start_time DATETIME NULL,
    end_time DATETIME NULL,
    total_marks DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    marks_per_question DECIMAL(6,2) NULL DEFAULT NULL,
    negative_marks DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_exams_duration CHECK (duration_minutes > 0),
    CONSTRAINT chk_exams_total_marks CHECK (total_marks >= 0),
    CONSTRAINT chk_exams_marks_per_question CHECK (marks_per_question IS NULL OR marks_per_question > 0),
    CONSTRAINT chk_exams_negative_marks CHECK (negative_marks >= 0),
    CONSTRAINT chk_exams_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED')),
    INDEX idx_exams_title (title),
    INDEX idx_exams_category (category),
    INDEX idx_exams_status (status),
    INDEX idx_exams_start_time (start_time),
    INDEX idx_exams_end_time (end_time),
    INDEX idx_exams_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. questions: Question bank items with four multiple-choice options
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS questions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    question_text TEXT NOT NULL,
    option_a VARCHAR(500) NOT NULL,
    option_b VARCHAR(500) NOT NULL,
    option_c VARCHAR(500) NOT NULL,
    option_d VARCHAR(500) NOT NULL,
    correct_option CHAR(1) NOT NULL,
    marks INT NOT NULL DEFAULT 1,
    category VARCHAR(100) NOT NULL DEFAULT 'General',
    difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_questions_correct_option CHECK (correct_option IN ('A', 'B', 'C', 'D')),
    CONSTRAINT chk_questions_marks CHECK (marks > 0),
    CONSTRAINT chk_questions_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    INDEX idx_questions_category (category),
    INDEX idx_questions_difficulty (difficulty),
    INDEX idx_questions_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. exam_questions: Mapping between exams and questions
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exam_questions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    exam_id INT NOT NULL,
    question_id INT NOT NULL,
    question_order INT NOT NULL DEFAULT 1,
    CONSTRAINT uk_exam_questions_pair UNIQUE (exam_id, question_id),
    INDEX idx_exam_questions_exam_id (exam_id),
    INDEX idx_exam_questions_question_id (question_id),
    INDEX idx_exam_questions_order (exam_id, question_order),
    CONSTRAINT fk_exam_questions_exam
        FOREIGN KEY (exam_id) REFERENCES exams (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_exam_questions_question
        FOREIGN KEY (question_id) REFERENCES questions (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. exam_attempts: Student exam sessions and evaluated scores
--    ON DELETE RESTRICT preserves historical attempt records.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exam_attempts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    exam_id INT NOT NULL,
    score DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    duration_minutes INT NOT NULL DEFAULT 30,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NULL DEFAULT NULL,
    submitted_at TIMESTAMP NULL DEFAULT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    total_questions INT NOT NULL DEFAULT 0,
    correct_count INT NOT NULL DEFAULT 0,
    incorrect_count INT NOT NULL DEFAULT 0,
    unanswered_count INT NOT NULL DEFAULT 0,
    total_possible_marks DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    marks_per_question_snapshot DECIMAL(6,2) NULL DEFAULT NULL,
    negative_marks_snapshot DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    evaluation_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    evaluated_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT uk_exam_attempts_student_exam UNIQUE (student_id, exam_id),
    CONSTRAINT chk_exam_attempts_duration CHECK (duration_minutes > 0),
    CONSTRAINT chk_exam_attempts_status CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'AUTO_SUBMITTED')),
    CONSTRAINT chk_exam_attempts_eval_status CHECK (evaluation_status IN ('PENDING', 'EVALUATED', 'FAILED')),
    INDEX idx_exam_attempts_student_id (student_id),
    INDEX idx_exam_attempts_exam_id (exam_id),
    INDEX idx_exam_attempts_status (status),
    INDEX idx_exam_attempts_eval_status (evaluation_status),
    CONSTRAINT fk_exam_attempts_student
        FOREIGN KEY (student_id) REFERENCES students (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_exam_attempts_exam
        FOREIGN KEY (exam_id) REFERENCES exams (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. student_answers: Per-question responses & immutable evaluation snapshots
--    ON DELETE RESTRICT protects answer and question history.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student_answers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    attempt_id INT NOT NULL,
    question_id INT NOT NULL,
    selected_option CHAR(1) NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    question_text_snapshot TEXT NULL,
    option_a_snapshot VARCHAR(500) NULL,
    option_b_snapshot VARCHAR(500) NULL,
    option_c_snapshot VARCHAR(500) NULL,
    option_d_snapshot VARCHAR(500) NULL,
    correct_option_snapshot CHAR(1) NULL,
    marks_snapshot DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    marks_awarded DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT uk_student_answers_attempt_question UNIQUE (attempt_id, question_id),
    CONSTRAINT chk_student_answers_option CHECK (selected_option IS NULL OR selected_option IN ('A', 'B', 'C', 'D')),
    INDEX idx_student_answers_attempt_id (attempt_id),
    INDEX idx_student_answers_question_id (question_id),
    CONSTRAINT fk_student_answers_attempt
        FOREIGN KEY (attempt_id) REFERENCES exam_attempts (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_student_answers_question
        FOREIGN KEY (question_id) REFERENCES questions (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
