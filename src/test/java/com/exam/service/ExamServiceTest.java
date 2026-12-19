package com.exam.service;

import com.exam.dao.ExamDAO;
import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.service.ExamService.OperationResult;
import com.exam.service.ExamService.OperationStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExamServiceTest {

    @Test
    void createExamRejectsInvalidDurationAndDateRanges() throws SQLException {
        ExamDAO dao = mock(ExamDAO.class);
        ExamService service = new ExamService(dao);

        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createExam("Java Test", "", "Java", "", "0",
                        "2026-12-20T10:00", "2026-12-20T12:00", "", "0", List.of()).status());

        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createExam("Java Test", "", "Java", "", "30",
                        "2026-12-20T12:00", "2026-12-20T10:00", "", "0", List.of()).status());

        assertEquals(OperationStatus.VALIDATION_ERROR,
                service.createExam("Java Test", "", "Java", "", "30",
                        "2026-12-20T10:00", "2026-12-20T12:00", "1.00", "2.00", List.of()).status());

        verify(dao, never()).createExamWithQuestions(any(), anyList());
    }

    @Test
    void createExamSucceedsWithValidConfig() throws SQLException {
        ExamDAO dao = mock(ExamDAO.class);
        when(dao.createExamWithQuestions(any(Exam.class), eq(List.of(1, 2)))).thenReturn(14);

        ExamService service = new ExamService(dao);
        OperationResult res = service.createExam(
                "Java Final", "OOP & JDBC", "Java", "Read carefully",
                "60", "2026-12-20T10:00", "2026-12-20T12:00", "2.0", "0.5", List.of(1, 2));

        assertTrue(res.isSuccess());
        assertEquals(OperationStatus.CREATED, res.status());
        assertEquals(14, res.examId());
    }

    @Test
    void publishExamRequiresAtLeastOneQuestionAndValidMarks() throws SQLException {
        ExamDAO dao = mock(ExamDAO.class);
        ExamService service = new ExamService(dao);

        Exam emptyDraft = new Exam();
        emptyDraft.setId(1);
        emptyDraft.setStatus(Exam.STATUS_DRAFT);
        emptyDraft.setQuestionCount(0);
        emptyDraft.setTotalMarks(BigDecimal.ZERO);
        emptyDraft.setStartTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        emptyDraft.setEndTime(LocalDateTime.of(2026, 12, 20, 12, 0));

        when(dao.findById(1)).thenReturn(Optional.of(emptyDraft));
        OperationResult failPublish = service.publishExam(1);
        assertEquals(OperationStatus.INVALID_STATE, failPublish.status());
        verify(dao, never()).updateStatus(1, Exam.STATUS_PUBLISHED);

        emptyDraft.setQuestionCount(3);
        emptyDraft.setTotalMarks(new BigDecimal("6.00"));
        OperationResult okPublish = service.publishExam(1);
        assertEquals(OperationStatus.PUBLISHED, okPublish.status());
        verify(dao).updateStatus(1, Exam.STATUS_PUBLISHED);
    }

    @Test
    void protectsPublishedAndAttemptedExamsFromUnsafeMutationOrDeletion() throws SQLException {
        ExamDAO dao = mock(ExamDAO.class);
        ExamService service = new ExamService(dao);

        Exam publishedWithAttempts = new Exam();
        publishedWithAttempts.setId(9);
        publishedWithAttempts.setStatus(Exam.STATUS_PUBLISHED);
        publishedWithAttempts.setQuestionCount(5);
        publishedWithAttempts.setAttemptCount(2);

        when(dao.findById(9)).thenReturn(Optional.of(publishedWithAttempts));

        assertEquals(OperationStatus.INVALID_STATE,
                service.updateExam(9, "New Title", "", "Java", "", "45",
                        "2026-12-20T10:00", "2026-12-20T12:00", "", "0").status());
        assertEquals(OperationStatus.INVALID_STATE,
                service.assignQuestions(9, List.of(10)).status());
        assertEquals(OperationStatus.INVALID_STATE,
                service.unpublishExam(9).status());
        assertEquals(OperationStatus.INVALID_STATE,
                service.deleteDraftExam(9).status());

        assertEquals(OperationStatus.CLOSED, service.closeExam(9).status());
        verify(dao).updateStatus(9, Exam.STATUS_CLOSED);
    }

    @Test
    void calculateTotalMarksSupportsFixedAndPerQuestionModes() {
        Question q1 = new Question();
        q1.setMarks(2);
        Question q2 = new Question();
        q2.setMarks(3);

        assertEquals(new BigDecimal("5"), ExamService.calculateTotalMarks(List.of(q1, q2), null));
        assertEquals(new BigDecimal("4.00"),
                ExamService.calculateTotalMarks(List.of(q1, q2), new BigDecimal("2.00")));
        assertEquals(BigDecimal.ZERO, ExamService.calculateTotalMarks(List.of(), new BigDecimal("2.00")));
    }

    @Test
    void draftExamCanBeDeletedOnlyWithZeroAttempts() throws SQLException {
        ExamDAO dao = mock(ExamDAO.class);
        ExamService service = new ExamService(dao);

        Exam draft = new Exam();
        draft.setId(3);
        draft.setStatus(Exam.STATUS_DRAFT);
        draft.setAttemptCount(0);

        when(dao.findById(3)).thenReturn(Optional.of(draft));
        when(dao.deleteDraftExam(3)).thenReturn(true);

        OperationResult res = service.deleteDraftExam(3);
        assertTrue(res.isSuccess());
        assertEquals(OperationStatus.DELETED, res.status());
    }
}
