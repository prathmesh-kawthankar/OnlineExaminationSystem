package com.exam.dao;

import com.exam.dao.AdminAnalyticsDAO.DashboardStats;
import com.exam.dao.AdminAnalyticsDAO.ExamAnalytics;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminAnalyticsDAOTest {

    @Test
    void getDashboardStatsMapsAllCounts() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true);
        when(rs.getInt("total_students")).thenReturn(12);
        when(rs.getInt("active_questions")).thenReturn(45);
        when(rs.getInt("total_questions")).thenReturn(50);
        when(rs.getInt("total_exams")).thenReturn(6);
        when(rs.getInt("published_exams")).thenReturn(3);
        when(rs.getInt("draft_exams")).thenReturn(2);
        when(rs.getInt("closed_exams")).thenReturn(1);
        when(rs.getInt("total_attempts")).thenReturn(20);
        when(rs.getInt("completed_attempts")).thenReturn(18);
        when(rs.getInt("pending_evaluations")).thenReturn(0);

        AdminAnalyticsDAO dao = new AdminAnalyticsDAO(() -> conn);
        DashboardStats stats = dao.getDashboardStats();

        assertEquals(12, stats.totalStudents());
        assertEquals(45, stats.activeQuestions());
        assertEquals(3, stats.publishedExams());
        assertEquals(18, stats.completedAttempts());
    }

    @Test
    void getExamAnalyticsComputesPassAndCompletionRatesAndQuestionPerformance() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement aggPs = mock(PreparedStatement.class);
        ResultSet aggRs = mock(ResultSet.class);
        PreparedStatement qPerfPs = mock(PreparedStatement.class);
        ResultSet qPerfRs = mock(ResultSet.class);

        when(conn.prepareStatement(contains("FROM exam_attempts WHERE exam_id = ?"))).thenReturn(aggPs);
        when(aggPs.executeQuery()).thenReturn(aggRs);
        when(aggRs.next()).thenReturn(true);
        when(aggRs.getInt("participants")).thenReturn(4);
        when(aggRs.getInt("completed_count")).thenReturn(3);
        when(aggRs.getInt("evaluated_count")).thenReturn(3);
        when(aggRs.getInt("pass_count")).thenReturn(2);
        when(aggRs.getBigDecimal("avg_score")).thenReturn(new BigDecimal("6.50"));
        when(aggRs.getBigDecimal("max_score")).thenReturn(new BigDecimal("10.00"));
        when(aggRs.getBigDecimal("min_score")).thenReturn(new BigDecimal("2.00"));

        when(conn.prepareStatement(contains("GROUP BY sa.question_id"))).thenReturn(qPerfPs);
        when(qPerfPs.executeQuery()).thenReturn(qPerfRs);
        when(qPerfRs.next()).thenReturn(true, false);
        when(qPerfRs.getInt("question_id")).thenReturn(10);
        when(qPerfRs.getString("q_text")).thenReturn("What is SQL?");
        when(qPerfRs.getInt("total_responses")).thenReturn(3);
        when(qPerfRs.getInt("correct_responses")).thenReturn(2);

        AdminAnalyticsDAO dao = new AdminAnalyticsDAO(() -> conn);
        ExamAnalytics analytics = dao.getExamAnalytics(5);

        assertEquals(4, analytics.participants());
        assertEquals(3, analytics.completedCount());
        assertEquals(new BigDecimal("75.00"), analytics.completionRate());
        assertEquals(new BigDecimal("66.67"), analytics.passPercentage());
        assertEquals(new BigDecimal("6.50"), analytics.averageScore());
        assertEquals(1, analytics.questionPerformances().size());
        assertEquals(new BigDecimal("66.67"), analytics.questionPerformances().get(0).correctPercentage());
    }
}
