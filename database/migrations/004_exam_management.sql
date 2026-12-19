-- ============================================================================
-- Migration 004: Exam Creation & Management enhancements
-- Adds schedule, category, instructions, marking config, and status to exams,
-- plus question_order to exam_questions. Safe and repeatable on MySQL 8.0.
-- ============================================================================

USE online_examination_system;

-- Update total_marks type and check constraint so DRAFT exams can start with 0 marks
SET @chk_exists = (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = 'online_examination_system'
      AND table_name = 'exams'
      AND constraint_name = 'chk_exams_total_marks'
);
SET @sql_drop_chk = IF(
    @chk_exists > 0,
    'ALTER TABLE exams DROP CHECK chk_exams_total_marks',
    'SELECT ''chk_exams_total_marks absent'' AS status'
);
PREPARE stmt FROM @sql_drop_chk;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

ALTER TABLE exams
    MODIFY COLUMN total_marks DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    ADD CONSTRAINT chk_exams_total_marks CHECK (total_marks >= 0);

-- Add category
SET @col_cat = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exams' AND column_name='category');
SET @sql = IF(@col_cat = 0, 'ALTER TABLE exams ADD COLUMN category VARCHAR(100) NOT NULL DEFAULT ''General'' AFTER description, ADD INDEX idx_exams_category (category)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Add instructions
SET @col_inst = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exams' AND column_name='instructions');
SET @sql = IF(@col_inst = 0, 'ALTER TABLE exams ADD COLUMN instructions TEXT NULL AFTER category', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Add start_time
SET @col_st = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exams' AND column_name='start_time');
SET @sql = IF(@col_st = 0, 'ALTER TABLE exams ADD COLUMN start_time DATETIME NULL AFTER duration_minutes, ADD INDEX idx_exams_start_time (start_time)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Add end_time
SET @col_et = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exams' AND column_name='end_time');
SET @sql = IF(@col_et = 0, 'ALTER TABLE exams ADD COLUMN end_time DATETIME NULL AFTER start_time, ADD INDEX idx_exams_end_time (end_time)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Add marks_per_question
SET @col_mpq = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exams' AND column_name='marks_per_question');
SET @sql = IF(@col_mpq = 0, 'ALTER TABLE exams ADD COLUMN marks_per_question DECIMAL(6,2) NULL DEFAULT NULL AFTER total_marks, ADD CONSTRAINT chk_exams_marks_per_question CHECK (marks_per_question IS NULL OR marks_per_question > 0)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Add negative_marks
SET @col_nm = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exams' AND column_name='negative_marks');
SET @sql = IF(@col_nm = 0, 'ALTER TABLE exams ADD COLUMN negative_marks DECIMAL(6,2) NOT NULL DEFAULT 0.00 AFTER marks_per_question, ADD CONSTRAINT chk_exams_negative_marks CHECK (negative_marks >= 0)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Add status
SET @col_status = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exams' AND column_name='status');
SET @sql = IF(@col_status = 0, 'ALTER TABLE exams ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT ''DRAFT'' AFTER negative_marks, ADD CONSTRAINT chk_exams_status CHECK (status IN (''DRAFT'', ''PUBLISHED'', ''CLOSED'')), ADD INDEX idx_exams_status (status)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Add question_order to exam_questions
SET @col_qord = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_questions' AND column_name='question_order');
SET @sql = IF(@col_qord = 0, 'ALTER TABLE exam_questions ADD COLUMN question_order INT NOT NULL DEFAULT 1 AFTER question_id, ADD INDEX idx_exam_questions_order (exam_id, question_order)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
