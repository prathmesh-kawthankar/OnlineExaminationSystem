package com.exam.dao;

import com.exam.model.Exam;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExamDAOTest {

    @Test
    void createExamWithQuestionsDeduplicatesAndRecalculatesTotalMarksInTransaction() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement insertExamPs = mock(PreparedStatement.class);
        ResultSet examKeys = mock(ResultSet.class);
        PreparedStatement existingIdsPs = mock(PreparedStatement.class);
        ResultSet existingIdsRs = mock(ResultSet.class);
        PreparedStatement maxOrderPs = mock(PreparedStatement.class);
        ResultSet maxOrderRs = mock(ResultSet.class);
        PreparedStatement activeCheckPs = mock(PreparedStatement.class);
        ResultSet activeCheckRs = mock(ResultSet.class);
        PreparedStatement insertEqPs = mock(PreparedStatement.class);
        PreparedStatement countEqPs = mock(PreparedStatement.class);
        ResultSet countEqRs = mock(ResultSet.class);
        PreparedStatement updateMarksPs = mock(PreparedStatement.class);

        when(conn.getAutoCommit()).thenReturn(true);
        when(conn.prepareStatement(contains("INSERT INTO exams"), eq(Statement.RETURN_GENERATED_KEYS)))
                .thenReturn(insertExamPs);
        when(insertExamPs.getGeneratedKeys()).thenReturn(examKeys);
        when(examKeys.next()).thenReturn(true);
        when(examKeys.getInt(1)).thenReturn(7);

        when(conn.prepareStatement(eq("SELECT question_id FROM exam_questions WHERE exam_id = ?")))
                .thenReturn(existingIdsPs);
        when(existingIdsPs.executeQuery()).thenReturn(existingIdsRs);
        when(existingIdsRs.next()).thenReturn(false);

        when(conn.prepareStatement(eq("SELECT COALESCE(MAX(question_order), 0) FROM exam_questions WHERE exam_id = ?")))
                .thenReturn(maxOrderPs);
        when(maxOrderPs.executeQuery()).thenReturn(maxOrderRs);
        when(maxOrderRs.next()).thenReturn(true);
        when(maxOrderRs.getInt(1)).thenReturn(0);

        when(conn.prepareStatement(eq("SELECT 1 FROM questions WHERE id = ? AND is_active = TRUE LIMIT 1")))
                .thenReturn(activeCheckPs);
        when(activeCheckPs.executeQuery()).thenReturn(activeCheckRs);
        when(activeCheckRs.next()).thenReturn(true, true);

        when(conn.prepareStatement(eq("INSERT INTO exam_questions (exam_id, question_id, question_order) VALUES (?, ?, ?)")))
                .thenReturn(insertEqPs);

        when(conn.prepareStatement(eq("SELECT COUNT(*) AS q_count FROM exam_questions WHERE exam_id = ?")))
                .thenReturn(countEqPs);
        when(countEqPs.executeQuery()).thenReturn(countEqRs);
        when(countEqRs.next()).thenReturn(true);
        when(countEqRs.getInt("q_count")).thenReturn(2);

        when(conn.prepareStatement(eq("UPDATE exams SET total_marks = ? WHERE id = ?")))
                .thenReturn(updateMarksPs);

        Exam exam = new Exam();
        exam.setTitle("Java Midterm");
        exam.setCategory("Java");
        exam.setDurationMinutes(45);
        exam.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        exam.setEndTime(LocalDateTime.of(2026, 12, 20, 12, 0));
        exam.setMarksPerQuestion(new BigDecimal("2.50"));
        exam.setNegativeMarks(new BigDecimal("0.50"));

        ExamDAO dao = new ExamDAO(() -> conn);
        int id = dao.createExamWithQuestions(exam, List.of(10, 10, 11));

        assertEquals(7, id);
        verify(insertEqPs).setInt(2, 10);
        verify(insertEqPs).setInt(2, 11);
        verify(updateMarksPs).setBigDecimal(1, new BigDecimal("5.00"));
        verify(conn).commit();
    }

    @Test
    void deleteDraftExamEnforcesDraftAndNoAttemptsGuard() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);

        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeUpdate()).thenReturn(0).thenReturn(1);

        ExamDAO dao = new ExamDAO(() -> conn);
        assertFalse(dao.deleteDraftExam(5));
        assertTrue(dao.deleteDraftExam(6));
    }
}
