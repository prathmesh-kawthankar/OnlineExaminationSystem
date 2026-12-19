-- ============================================================================
-- Migration 005: Student Examination Attempt timing & duplicate prevention
-- Adds duration_minutes, expires_at, and unique (student_id, exam_id) to
-- exam_attempts. Safe and repeatable on MySQL 8.0.
-- ============================================================================

USE online_examination_system;

SET @col_dur = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='duration_minutes');
SET @sql = IF(@col_dur = 0, 'ALTER TABLE exam_attempts ADD COLUMN duration_minutes INT NOT NULL DEFAULT 30 AFTER score, ADD CONSTRAINT chk_exam_attempts_duration CHECK (duration_minutes > 0)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @col_exp = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='expires_at');
SET @sql = IF(@col_exp = 0, 'ALTER TABLE exam_attempts ADD COLUMN expires_at TIMESTAMP NULL DEFAULT NULL AFTER started_at', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @uk_exists = (SELECT COUNT(*) FROM information_schema.table_constraints WHERE constraint_schema='online_examination_system' AND table_name='exam_attempts' AND constraint_name='uk_exam_attempts_student_exam');
SET @sql = IF(@uk_exists = 0, 'ALTER TABLE exam_attempts ADD CONSTRAINT uk_exam_attempts_student_exam UNIQUE (student_id, exam_id)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
