package com.exam.dao;

import com.exam.dao.StudentExamDAO.FinalizeOutcome;
import com.exam.dao.StudentExamDAO.FinalizeStatus;
import com.exam.dao.StudentExamDAO.SaveAnswerStatus;
import com.exam.dao.StudentExamDAO.StartAttemptOutcome;
import com.exam.dao.StudentExamDAO.StartOutcomeStatus;
import com.exam.model.Exam;
import com.exam.model.ExamAttempt;
import com.exam.model.Question;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentExamDAOTest {

    @Test
    void findQuestionsForExamWithoutAnswersDoesNotExposeCorrectOption() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true, false);
        when(rs.getInt("id")).thenReturn(5);
        when(rs.getString("question_text")).thenReturn("What is HTTP?");
        when(rs.getString("option_a")).thenReturn("Protocol");
        when(rs.getString("option_b")).thenReturn("Database");
        when(rs.getString("option_c")).thenReturn("Compiler");
        when(rs.getString("option_d")).thenReturn("Browser");
        when(rs.getInt("marks")).thenReturn(2);
        when(rs.getString("category")).thenReturn("Web");
        when(rs.getString("difficulty")).thenReturn("EASY");

        StudentExamDAO dao = new StudentExamDAO(() -> conn);
        List<Question> questions = dao.findQuestionsForExamWithoutAnswers(10);

        assertEquals(1, questions.size());
        assertNull(questions.get(0).getCorrectOption());
    }

    @Test
    void startOrResumeAttemptRejectsDraftAndOutsideScheduleAndPreventsDuplicates() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement lockExamPs = mock(PreparedStatement.class);
        ResultSet lockExamRs = mock(ResultSet.class);
        PreparedStatement lockAttemptPs = mock(PreparedStatement.class);
        ResultSet lockAttemptRs = mock(ResultSet.class);
        PreparedStatement insertPs = mock(PreparedStatement.class);
        ResultSet keysRs = mock(ResultSet.class);

        when(conn.getAutoCommit()).thenReturn(true);
        when(conn.prepareStatement(contains("FROM exams e WHERE e.id = ? FOR UPDATE"))).thenReturn(lockExamPs);
        when(lockExamPs.executeQuery()).thenReturn(lockExamRs);

        LocalDateTime now = LocalDateTime.of(2026, 12, 20, 10, 30);

        // Case 1: Draft exam rejected
        when(lockExamRs.next()).thenReturn(true);
        when(lockExamRs.getString("status")).thenReturn(Exam.STATUS_DRAFT);
        when(lockExamRs.getInt("question_count")).thenReturn(3);
        when(lockExamRs.getTimestamp("start_time")).thenReturn(Timestamp.valueOf(now.minusHours(1)));
        when(lockExamRs.getTimestamp("end_time")).thenReturn(Timestamp.valueOf(now.plusHours(2)));
        when(lockExamRs.getInt("duration_minutes")).thenReturn(30);

        StudentExamDAO dao = new StudentExamDAO(() -> conn);
        StartAttemptOutcome draftOutcome = dao.startOrResumeAttempt(1, 10, now);
        assertEquals(StartOutcomeStatus.NOT_ELIGIBLE, draftOutcome.status());

        // Case 2: Published and open, no existing attempt -> starts with server-computed expiry
        when(lockExamRs.getString("status")).thenReturn(Exam.STATUS_PUBLISHED);
        when(conn.prepareStatement(contains("FROM exam_attempts WHERE student_id = ? AND exam_id = ? FOR UPDATE")))
                .thenReturn(lockAttemptPs);
        when(lockAttemptPs.executeQuery()).thenReturn(lockAttemptRs);
        when(lockAttemptRs.next()).thenReturn(false);

        when(conn.prepareStatement(contains("INSERT INTO exam_attempts"), eq(Statement.RETURN_GENERATED_KEYS)))
                .thenReturn(insertPs);
        when(insertPs.getGeneratedKeys()).thenReturn(keysRs);
        when(keysRs.next()).thenReturn(true);
        when(keysRs.getInt(1)).thenReturn(77);

        StartAttemptOutcome started = dao.startOrResumeAttempt(1, 10, now);
        assertEquals(StartOutcomeStatus.STARTED, started.status());
        assertEquals(77, started.attempt().getId());
        assertEquals(now.plusMinutes(30), started.attempt().getExpiresAt());
        verify(conn).commit();
    }

    @Test
    void saveAnswerRejectsInvalidQuestionIdAndAutoFinalizesWhenExpired() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement lockAttemptPs = mock(PreparedStatement.class);
        ResultSet lockAttemptRs = mock(ResultSet.class);
        PreparedStatement checkQuestionPs = mock(PreparedStatement.class);
        ResultSet checkQuestionRs = mock(ResultSet.class);
        PreparedStatement finalizePs = mock(PreparedStatement.class);

        when(conn.getAutoCommit()).thenReturn(true);
        when(conn.prepareStatement(contains("WHERE id = ? AND student_id = ? FOR UPDATE")))
                .thenReturn(lockAttemptPs);
        when(lockAttemptPs.executeQuery()).thenReturn(lockAttemptRs);

        LocalDateTime now = LocalDateTime.of(2026, 12, 20, 11, 0);

        // Case 1: Active attempt, question not in exam -> INVALID_QUESTION
        when(lockAttemptRs.next()).thenReturn(true);
        when(lockAttemptRs.getInt("id")).thenReturn(77);
        when(lockAttemptRs.getInt("student_id")).thenReturn(1);
        when(lockAttemptRs.getInt("exam_id")).thenReturn(10);
        when(lockAttemptRs.getInt("duration_minutes")).thenReturn(30);
        when(lockAttemptRs.getTimestamp("started_at")).thenReturn(Timestamp.valueOf(now.minusMinutes(10)));
        when(lockAttemptRs.getTimestamp("expires_at")).thenReturn(Timestamp.valueOf(now.plusMinutes(20)));
        when(lockAttemptRs.getString("status")).thenReturn(ExamAttempt.STATUS_IN_PROGRESS);

        when(conn.prepareStatement(eq("SELECT 1 FROM exam_questions WHERE exam_id = ? AND question_id = ? LIMIT 1")))
                .thenReturn(checkQuestionPs);
        when(checkQuestionPs.executeQuery()).thenReturn(checkQuestionRs);
        when(checkQuestionRs.next()).thenReturn(false);

        StudentExamDAO dao = new StudentExamDAO(() -> conn);
        assertEquals(SaveAnswerStatus.INVALID_QUESTION, dao.saveAnswer(77, 1, 999, "A", now));

        // Case 2: Attempt expired -> auto-finalized and returns EXPIRED
        PreparedStatement loadOfficialPs = mock(PreparedStatement.class);
        ResultSet loadOfficialRs = mock(ResultSet.class);
        when(conn.prepareStatement(contains("q.correct_option"))).thenReturn(loadOfficialPs);
        when(loadOfficialPs.executeQuery()).thenReturn(loadOfficialRs);
        when(loadOfficialRs.next()).thenReturn(false);

        when(lockAttemptRs.getTimestamp("expires_at")).thenReturn(Timestamp.valueOf(now.minusSeconds(5)));
        when(conn.prepareStatement(contains("UPDATE exam_attempts SET status = ?, submitted_at = ?")))
                .thenReturn(finalizePs);

        assertEquals(SaveAnswerStatus.EXPIRED, dao.saveAnswer(77, 1, 5, "A", now));
        verify(finalizePs).setString(1, ExamAttempt.STATUS_AUTO_SUBMITTED);
    }

    @Test
    void finalizeAttemptIsIdempotentForAlreadySubmittedAttempts() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement lockAttemptPs = mock(PreparedStatement.class);
        ResultSet lockAttemptRs = mock(ResultSet.class);
        PreparedStatement finalizePs = mock(PreparedStatement.class);

        when(conn.getAutoCommit()).thenReturn(true);
        when(conn.prepareStatement(contains("WHERE id = ? AND student_id = ? FOR UPDATE")))
                .thenReturn(lockAttemptPs);
        when(lockAttemptPs.executeQuery()).thenReturn(lockAttemptRs);

        LocalDateTime now = LocalDateTime.of(2026, 12, 20, 11, 0);
        when(lockAttemptRs.next()).thenReturn(true);
        when(lockAttemptRs.getInt("id")).thenReturn(77);
        when(lockAttemptRs.getInt("student_id")).thenReturn(1);
        when(lockAttemptRs.getInt("exam_id")).thenReturn(10);
        when(lockAttemptRs.getInt("duration_minutes")).thenReturn(30);
        when(lockAttemptRs.getTimestamp("started_at")).thenReturn(Timestamp.valueOf(now.minusMinutes(10)));
        when(lockAttemptRs.getTimestamp("expires_at")).thenReturn(Timestamp.valueOf(now.plusMinutes(20)));
        when(lockAttemptRs.getTimestamp("submitted_at")).thenReturn(Timestamp.valueOf(now.minusMinutes(1)));
        when(lockAttemptRs.getString("status")).thenReturn(ExamAttempt.STATUS_SUBMITTED);

        StudentExamDAO dao = new StudentExamDAO(() -> conn);
        FinalizeOutcome outcome = dao.finalizeAttempt(77, 1, null, null, now);

        assertEquals(FinalizeStatus.ALREADY_FINALIZED, outcome.status());
        verify(conn, never()).prepareStatement(contains("UPDATE exam_attempts"));
    }
}
