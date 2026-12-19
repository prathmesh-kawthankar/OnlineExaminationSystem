package com.exam.service;

import com.exam.dao.StudentExamDAO;
import com.exam.dao.StudentExamDAO.FinalizeOutcome;
import com.exam.dao.StudentExamDAO.FinalizeStatus;
import com.exam.dao.StudentExamDAO.SaveAnswerStatus;
import com.exam.dao.StudentExamDAO.StartAttemptOutcome;
import com.exam.dao.StudentExamDAO.StartOutcomeStatus;
import com.exam.model.ExamAttempt;
import com.exam.model.Question;
import com.exam.service.StudentExamService.ExamSessionData;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentExamServiceTest {

    private static final ZoneId ZONE = ZoneId.of("UTC");
    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-20T10:30:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZONE);

    @Test
    void startOrResumeRequiresConfirmationCheckbox() throws SQLException {
        StudentExamDAO dao = mock(StudentExamDAO.class);
        StudentExamService service = new StudentExamService(dao, FIXED_CLOCK);

        StartAttemptOutcome outcome = service.startOrResumeExam(5, 10, false);
        assertEquals(StartOutcomeStatus.NOT_ELIGIBLE, outcome.status());
        verify(dao, never()).startOrResumeAttempt(eq(5), eq(10), any());
    }

    @Test
    void loadExamSessionComputesRemainingSecondsAndAutoFinalizesExpiredAttempt() throws SQLException {
        StudentExamDAO dao = mock(StudentExamDAO.class);
        StudentExamService service = new StudentExamService(dao, FIXED_CLOCK);
        LocalDateTime now = LocalDateTime.ofInstant(FIXED_INSTANT, ZONE);

        // Active attempt with 600s remaining
        ExamAttempt active = new ExamAttempt();
        active.setId(77);
        active.setStudentId(5);
        active.setExamId(10);
        active.setStatus(ExamAttempt.STATUS_IN_PROGRESS);
        active.setExpiresAt(now.plusSeconds(600));

        when(dao.findAttemptByIdForStudent(77, 5)).thenReturn(Optional.of(active));
        when(dao.findQuestionsForExamWithoutAnswers(10)).thenReturn(List.of(new Question()));
        when(dao.findSavedAnswersMap(77)).thenReturn(Map.of(1, "B"));

        Optional<ExamSessionData> loaded = service.loadExamSession(77, 5);
        assertTrue(loaded.isPresent());
        assertEquals(600L, loaded.get().remainingSeconds());
        assertEquals("B", loaded.get().savedAnswers().get(1));

        // Expired attempt -> auto-finalized
        ExamAttempt expired = new ExamAttempt();
        expired.setId(88);
        expired.setStudentId(5);
        expired.setExamId(10);
        expired.setStatus(ExamAttempt.STATUS_IN_PROGRESS);
        expired.setExpiresAt(now.minusSeconds(10));

        ExamAttempt autoSubmitted = new ExamAttempt();
        autoSubmitted.setId(88);
        autoSubmitted.setStatus(ExamAttempt.STATUS_AUTO_SUBMITTED);

        when(dao.findAttemptByIdForStudent(88, 5)).thenReturn(Optional.of(expired));
        when(dao.finalizeAttempt(88, 5, null, null, now))
                .thenReturn(new FinalizeOutcome(FinalizeStatus.FINALIZED, autoSubmitted));

        Optional<ExamSessionData> expiredSession = service.loadExamSession(88, 5);
        assertTrue(expiredSession.isPresent());
        assertEquals(ExamAttempt.STATUS_AUTO_SUBMITTED, expiredSession.get().attempt().getStatus());
        assertEquals(0L, expiredSession.get().remainingSeconds());
    }

    @Test
    void saveAnswerNormalizesAndRejectsInvalidOption() throws SQLException {
        StudentExamDAO dao = mock(StudentExamDAO.class);
        StudentExamService service = new StudentExamService(dao, FIXED_CLOCK);
        LocalDateTime now = LocalDateTime.ofInstant(FIXED_INSTANT, ZONE);

        when(dao.saveAnswer(77, 5, 1, "C", now)).thenReturn(SaveAnswerStatus.SAVED);

        assertEquals(SaveAnswerStatus.INVALID_QUESTION, service.saveAnswer(77, 5, 1, "Z"));
        assertEquals(SaveAnswerStatus.SAVED, service.saveAnswer(77, 5, 1, " c "));
    }

    @Test
    void getStudentResultDetailBlocksInProgressAttemptsFromExposingAnswers() throws SQLException {
        StudentExamDAO dao = mock(StudentExamDAO.class);
        StudentExamService service = new StudentExamService(dao, FIXED_CLOCK);
        LocalDateTime now = LocalDateTime.ofInstant(FIXED_INSTANT, ZONE);

        ExamAttempt inProgress = new ExamAttempt();
        inProgress.setId(77);
        inProgress.setStudentId(5);
        inProgress.setStatus(ExamAttempt.STATUS_IN_PROGRESS);
        inProgress.setExpiresAt(now.plusMinutes(10));

        when(dao.findAttemptByIdForStudent(77, 5)).thenReturn(Optional.of(inProgress));

        assertTrue(service.getStudentResultDetail(77, 5).isEmpty());
        verify(dao, never()).findResultAnswers(77);
    }
}
