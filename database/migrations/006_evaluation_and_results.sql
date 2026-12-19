-- ============================================================================
-- Migration 006: Automatic Evaluation & Historical Result Snapshots
-- Safe and repeatable on MySQL 8.0 without dropping existing data.
-- ============================================================================

USE online_examination_system;

SET @chk_score = (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = 'online_examination_system'
      AND table_name = 'exam_attempts'
      AND constraint_name = 'chk_exam_attempts_score'
);
SET @sql = IF(@chk_score > 0, 'ALTER TABLE exam_attempts DROP CHECK chk_exam_attempts_score', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

ALTER TABLE exam_attempts MODIFY COLUMN score DECIMAL(8,2) NOT NULL DEFAULT 0.00;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='total_questions');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN total_questions INT NOT NULL DEFAULT 0 AFTER status', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='correct_count');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN correct_count INT NOT NULL DEFAULT 0 AFTER total_questions', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='incorrect_count');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN incorrect_count INT NOT NULL DEFAULT 0 AFTER correct_count', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='unanswered_count');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN unanswered_count INT NOT NULL DEFAULT 0 AFTER incorrect_count', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='total_possible_marks');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN total_possible_marks DECIMAL(8,2) NOT NULL DEFAULT 0.00 AFTER unanswered_count', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='percentage');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00 AFTER total_possible_marks', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='marks_per_question_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN marks_per_question_snapshot DECIMAL(6,2) NULL DEFAULT NULL AFTER percentage', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='negative_marks_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN negative_marks_snapshot DECIMAL(6,2) NOT NULL DEFAULT 0.00 AFTER marks_per_question_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='evaluation_status');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN evaluation_status VARCHAR(20) NOT NULL DEFAULT ''PENDING'' AFTER negative_marks_snapshot, ADD CONSTRAINT chk_exam_attempts_eval_status CHECK (evaluation_status IN (''PENDING'', ''EVALUATED'', ''FAILED'')), ADD INDEX idx_exam_attempts_eval_status (evaluation_status)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='exam_attempts' AND column_name='evaluated_at');
SET @sql = IF(@c = 0, 'ALTER TABLE exam_attempts ADD COLUMN evaluated_at TIMESTAMP NULL DEFAULT NULL AFTER evaluation_status', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Snapshot columns on student_answers
SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='question_text_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN question_text_snapshot TEXT NULL AFTER is_correct', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='option_a_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN option_a_snapshot VARCHAR(500) NULL AFTER question_text_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='option_b_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN option_b_snapshot VARCHAR(500) NULL AFTER option_a_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='option_c_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN option_c_snapshot VARCHAR(500) NULL AFTER option_b_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='option_d_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN option_d_snapshot VARCHAR(500) NULL AFTER option_c_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='correct_option_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN correct_option_snapshot CHAR(1) NULL AFTER option_d_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='marks_snapshot');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN marks_snapshot DECIMAL(6,2) NOT NULL DEFAULT 0.00 AFTER correct_option_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @c = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='online_examination_system' AND table_name='student_answers' AND column_name='marks_awarded');
SET @sql = IF(@c = 0, 'ALTER TABLE student_answers ADD COLUMN marks_awarded DECIMAL(6,2) NOT NULL DEFAULT 0.00 AFTER marks_snapshot', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
