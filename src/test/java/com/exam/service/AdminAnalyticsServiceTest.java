package com.exam.service;

import com.exam.dao.AdminAnalyticsDAO;
import com.exam.model.ExamAttempt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminAnalyticsServiceTest {

    @Test
    void buildExamResultsCsvEscapesFormulaInjectionAndExcludesCredentials() throws SQLException {
        AdminAnalyticsDAO dao = mock(AdminAnalyticsDAO.class);
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(5);
        attempt.setStudentFullName("=CMD()");
        attempt.setStudentUsername("student01");
        attempt.setStudentEmail("student@example.com");
        attempt.setExamTitle("Java, Basics");
        attempt.setScore(new BigDecimal("8.00"));
        attempt.setTotalPossibleMarks(new BigDecimal("10.00"));
        attempt.setPercentage(new BigDecimal("80.00"));
        attempt.setCorrectCount(4);
        attempt.setIncorrectCount(0);
        attempt.setUnansweredCount(1);
        attempt.setStatus(ExamAttempt.STATUS_SUBMITTED);
        attempt.setEvaluationStatus(ExamAttempt.EVAL_EVALUATED);
        attempt.setSubmittedAt(LocalDateTime.of(2026, 12, 20, 11, 0));

        when(dao.findResultsForExport(3)).thenReturn(List.of(attempt));

        AdminAnalyticsService service = new AdminAnalyticsService(dao);
        String csv = service.buildExamResultsCsv(3);

        assertTrue(csv.contains("'=CMD()"));
        assertTrue(csv.contains("\"Java, Basics\""));
        assertTrue(csv.contains("PASS"));
        assertFalse(csv.contains("$2a$"));
    }

    @Test
    void getResultsPageClampsPaginationAndLoadsAnalyticsForSelectedExam() throws SQLException {
        AdminAnalyticsDAO dao = mock(AdminAnalyticsDAO.class);
        when(dao.countResults(2, "alice", "PASS")).thenReturn(15);
        when(dao.findResults(2, "alice", "PASS", "score_desc", 10, 10)).thenReturn(List.of(new ExamAttempt()));

        AdminAnalyticsService service = new AdminAnalyticsService(dao);
        AdminAnalyticsService.ResultsPage page = service.getResultsPage(2, " alice ", "PASS", "score_desc", 99);

        assertEquals(2, page.totalPages());
        assertEquals(2, page.currentPage());
        verify(dao).getExamAnalytics(2);
    }
}
