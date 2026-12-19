package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.service.AdminAnalyticsService;
import com.exam.service.ExamService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Streams a formula-injection-safe CSV export of results for a selected examination.
 */
@WebServlet(name = "AdminResultExportServlet", urlPatterns = {"/admin/results/export"})
public class AdminResultExportServlet extends HttpServlet {

    private static final String RESULTS_PATH = "/admin/results";
    private static final String LOGIN_PATH = "/admin/login";

    private final AdminAnalyticsService analyticsService;
    private final ExamService examService;

    public AdminResultExportServlet() {
        this(new AdminAnalyticsService(), new ExamService());
    }

    public AdminResultExportServlet(AdminAnalyticsService analyticsService, ExamService examService) {
        this.analyticsService = Objects.requireNonNull(analyticsService, "analyticsService must not be null");
        this.examService = Objects.requireNonNull(examService, "examService must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!AdminAuthFilter.isAuthenticatedAdmin(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        int examId = parsePositiveInt(request.getParameter("examId"));
        if (examId <= 0) {
            response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=select_exam");
            return;
        }

        try {
            if (examService.getExamById(examId).isEmpty()) {
                response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=not_found");
                return;
            }
            String csvContent = analyticsService.buildExamResultsCsv(examId);
            response.setCharacterEncoding("UTF-8");
            response.setContentType("text/csv; charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=\"exam-" + examId + "-results.csv\"");
            response.getWriter().write(csvContent);
        } catch (SQLException ex) {
            System.err.println("[AdminResultExportServlet] Database error exporting CSV: " + ex.getMessage());
            response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=db_error");
        }
    }

    private static int parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return -1;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
