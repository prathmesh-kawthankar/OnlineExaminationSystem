-- ============================================================================
-- Migration 003: Enhance questions table with category, difficulty, and
-- archival support (is_active) for Question Bank management.
-- Safe and repeatable on existing databases without dropping data.
-- ============================================================================

USE online_examination_system;

-- Add category column if missing
SET @col_cat = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'online_examination_system' AND table_name = 'questions' AND column_name = 'category'
);
SET @sql_cat = IF(
    @col_cat = 0,
    'ALTER TABLE questions ADD COLUMN category VARCHAR(100) NOT NULL DEFAULT ''General'' AFTER marks, ADD INDEX idx_questions_category (category)',
    'SELECT ''questions.category already exists'' AS status'
);
PREPARE stmt_cat FROM @sql_cat;
EXECUTE stmt_cat;
DEALLOCATE PREPARE stmt_cat;

-- Add difficulty column if missing
SET @col_diff = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'online_examination_system' AND table_name = 'questions' AND column_name = 'difficulty'
);
SET @sql_diff = IF(
    @col_diff = 0,
    'ALTER TABLE questions ADD COLUMN difficulty VARCHAR(20) NOT NULL DEFAULT ''MEDIUM'' AFTER category, ADD CONSTRAINT chk_questions_difficulty CHECK (difficulty IN (''EASY'', ''MEDIUM'', ''HARD'')), ADD INDEX idx_questions_difficulty (difficulty)',
    'SELECT ''questions.difficulty already exists'' AS status'
);
PREPARE stmt_diff FROM @sql_diff;
EXECUTE stmt_diff;
DEALLOCATE PREPARE stmt_diff;

-- Add is_active column if missing
SET @col_active = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'online_examination_system' AND table_name = 'questions' AND column_name = 'is_active'
);
SET @sql_active = IF(
    @col_active = 0,
    'ALTER TABLE questions ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE AFTER difficulty, ADD INDEX idx_questions_is_active (is_active)',
    'SELECT ''questions.is_active already exists'' AS status'
);
PREPARE stmt_active FROM @sql_active;
EXECUTE stmt_active;
DEALLOCATE PREPARE stmt_active;
