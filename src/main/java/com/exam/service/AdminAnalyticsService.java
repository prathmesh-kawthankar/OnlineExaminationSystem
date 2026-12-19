package com.exam.service;

import com.exam.dao.AdminAnalyticsDAO;
import com.exam.dao.AdminAnalyticsDAO.DashboardStats;
import com.exam.dao.AdminAnalyticsDAO.ExamAnalytics;
import com.exam.dao.AdminAnalyticsDAO.StudentSummary;
import com.exam.model.ExamAttempt;
import com.exam.model.Student;
import com.exam.model.StudentAnswer;
import com.exam.util.CsvExportUtil;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Service layer for administrator statistics, result inspection, analytics, CSV export, and student management.
 */
public class AdminAnalyticsService {

    public static final int DEFAULT_PAGE_SIZE = 10;
    private static final DateTimeFormatter CSV_DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AdminAnalyticsDAO analyticsDAO;

    public AdminAnalyticsService() {
        this(new AdminAnalyticsDAO());
    }

    public AdminAnalyticsService(AdminAnalyticsDAO analyticsDAO) {
        this.analyticsDAO = Objects.requireNonNull(analyticsDAO, "analyticsDAO must not be null");
    }

    public record ResultsPage(
            List<ExamAttempt> results,
            int totalCount,
            int currentPage,
            int totalPages,
            ExamAnalytics examAnalytics) {
    }

    public record AdminResultDetail(ExamAttempt attempt, List<StudentAnswer> answers) {
    }

    public record StudentsPage(
            List<StudentSummary> students,
            int totalCount,
            int currentPage,
            int totalPages) {
    }

    public record StudentProfileData(Student student, List<ExamAttempt> examHistory) {
    }

    public DashboardStats getDashboardStats() throws SQLException {
        return analyticsDAO.getDashboardStats();
    }

    public ResultsPage getResultsPage(Integer examId,
                                      String searchQuery,
                                      String statusFilter,
                                      String sortBy,
                                      int requestedPage) throws SQLException {
        String cleanSearch = searchQuery == null ? "" : searchQuery.trim();
        String cleanStatus = statusFilter == null ? "" : statusFilter.trim();
        String cleanSort = sortBy == null ? "submitted_desc" : sortBy.trim();

        int total = analyticsDAO.countResults(examId, cleanSearch, cleanStatus);
        int totalPages = total == 0 ? 1 : (int) Math.ceil((double) total / DEFAULT_PAGE_SIZE);
        int currentPage = Math.max(1, Math.min(requestedPage, totalPages));
        int offset = (currentPage - 1) * DEFAULT_PAGE_SIZE;

        List<ExamAttempt> items = analyticsDAO.findResults(
                examId, cleanSearch, cleanStatus, cleanSort, DEFAULT_PAGE_SIZE, offset);
        ExamAnalytics examAnalytics = (examId != null && examId > 0)
                ? analyticsDAO.getExamAnalytics(examId)
                : null;

        return new ResultsPage(items, total, currentPage, totalPages, examAnalytics);
    }

    public Optional<AdminResultDetail> getResultDetail(int attemptId) throws SQLException {
        Optional<ExamAttempt> attemptOpt = analyticsDAO.findResultDetail(attemptId);
        if (attemptOpt.isEmpty()) {
            return Optional.empty();
        }
        List<StudentAnswer> answers = analyticsDAO.findAttemptAnswers(attemptId);
        return Optional.of(new AdminResultDetail(attemptOpt.get(), answers));
    }

    /**
     * Generates an RFC-4180 CSV export for a single selected exam with formula-injection protection.
     */
    public String buildExamResultsCsv(int examId) throws SQLException {
        List<ExamAttempt> rows = analyticsDAO.findResultsForExport(examId);
        StringBuilder csv = new StringBuilder();
        csv.append("Attempt ID,Student Name,Username,Email,Exam Title,Score,Total Marks,Percentage,Correct,Incorrect,Unanswered,Result,Submission Status,Submitted At\n");

        for (ExamAttempt a : rows) {
            String resultLabel = a.isEvaluated() ? (a.isPassed() ? "PASS" : "FAIL") : "PENDING";
            String submittedAt = a.getSubmittedAt() != null ? a.getSubmittedAt().format(CSV_DT_FMT) : "";

            csv.append(a.getId()).append(',')
                    .append(CsvExportUtil.escapeField(a.getStudentFullName())).append(',')
                    .append(CsvExportUtil.escapeField(a.getStudentUsername())).append(',')
                    .append(CsvExportUtil.escapeField(a.getStudentEmail())).append(',')
                    .append(CsvExportUtil.escapeField(a.getExamTitle())).append(',')
                    .append(a.getScore()).append(',')
                    .append(a.getTotalPossibleMarks()).append(',')
                    .append(a.getPercentage()).append("%,")
                    .append(a.getCorrectCount()).append(',')
                    .append(a.getIncorrectCount()).append(',')
                    .append(a.getUnansweredCount()).append(',')
                    .append(resultLabel).append(',')
                    .append(CsvExportUtil.escapeField(a.getStatus())).append(',')
                    .append(CsvExportUtil.escapeField(submittedAt))
                    .append('\n');
        }
        return csv.toString();
    }

    public StudentsPage getStudentsPage(String searchQuery, int requestedPage) throws SQLException {
        String cleanSearch = searchQuery == null ? "" : searchQuery.trim();
        int total = analyticsDAO.countStudents(cleanSearch);
        int totalPages = total == 0 ? 1 : (int) Math.ceil((double) total / DEFAULT_PAGE_SIZE);
        int currentPage = Math.max(1, Math.min(requestedPage, totalPages));
        int offset = (currentPage - 1) * DEFAULT_PAGE_SIZE;

        List<StudentSummary> students = analyticsDAO.findStudents(cleanSearch, DEFAULT_PAGE_SIZE, offset);
        return new StudentsPage(students, total, currentPage, totalPages);
    }

    public Optional<StudentProfileData> getStudentProfile(int studentId) throws SQLException {
        Optional<Student> studentOpt = analyticsDAO.findStudentById(studentId);
        if (studentOpt.isEmpty()) {
            return Optional.empty();
        }
        List<ExamAttempt> history = analyticsDAO.findStudentExamHistory(studentId);
        return Optional.of(new StudentProfileData(studentOpt.get(), history));
    }
}
