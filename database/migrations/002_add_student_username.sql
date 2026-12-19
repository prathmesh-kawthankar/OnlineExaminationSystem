-- ============================================================================
-- Migration 002: Add unique username column to students table
-- Safe to run on an existing base schema without dropping data/tables.
-- ============================================================================

USE online_examination_system;

SET @col_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = 'online_examination_system'
      AND table_name = 'students'
      AND column_name = 'username'
);

SET @sql_add_col = IF(
    @col_exists = 0,
    'ALTER TABLE students ADD COLUMN username VARCHAR(50) NOT NULL AFTER email, ADD CONSTRAINT uk_students_username UNIQUE (username)',
    'SELECT ''students.username already exists'' AS status'
);

PREPARE stmt FROM @sql_add_col;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
