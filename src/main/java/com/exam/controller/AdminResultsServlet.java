package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Exam;
import com.exam.service.AdminAnalyticsService;
import com.exam.service.AdminAnalyticsService.AdminResultDetail;
import com.exam.service.AdminAnalyticsService.ResultsPage;
import com.exam.service.ExamService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Displays exam results, exam-level analytics, and individual read-only attempt details for admins.
 */
@WebServlet(name = "AdminResultsServlet", urlPatterns = {"/admin/results", "/admin/results/view"})
public class AdminResultsServlet extends HttpServlet {

    private static final String RESULTS_VIEW = "/WEB-INF/views/admin/results.jsp";
    private static final String RESULT_DETAIL_VIEW = "/WEB-INF/views/admin/result-detail.jsp";
    private static final String RESULTS_PATH = "/admin/results";
    private static final String LOGIN_PATH = "/admin/login";

    private final AdminAnalyticsService analyticsService;
    private final ExamService examService;

    public AdminResultsServlet() {
        this(new AdminAnalyticsService(), new ExamService());
    }

    public AdminResultsServlet(AdminAnalyticsService analyticsService, ExamService examService) {
        this.analyticsService = Objects.requireNonNull(analyticsService, "analyticsService must not be null");
        this.examService = Objects.requireNonNull(examService, "examService must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!AdminAuthFilter.isAuthenticatedAdmin(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));

        if (isDetailRequest(request)) {
            int attemptId = parsePositiveInt(request.getParameter("attemptId"));
            if (attemptId <= 0) {
                response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=not_found");
                return;
            }
            try {
                Optional<AdminResultDetail> detailOpt = analyticsService.getResultDetail(attemptId);
                if (detailOpt.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=not_found");
                    return;
                }
                request.setAttribute("resultDetail", detailOpt.get());
                request.getRequestDispatcher(RESULT_DETAIL_VIEW).forward(request, response);
            } catch (SQLException ex) {
                System.err.println("[AdminResultsServlet] Database error loading result detail: " + ex.getMessage());
                response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=db_error");
            }
            return;
        }

        int rawExamId = parsePositiveInt(request.getParameter("examId"));
        Integer selectedExamId = rawExamId > 0 ? rawExamId : null;
        String searchQuery = request.getParameter("q") == null ? "" : request.getParameter("q").trim();
        String statusFilter = request.getParameter("status") == null ? "" : request.getParameter("status").trim();
        String sortBy = request.getParameter("sort") == null ? "submitted_desc" : request.getParameter("sort").trim();
        int page = Math.max(1, parsePositiveInt(request.getParameter("page")));

        request.setAttribute("selectedExamId", selectedExamId);
        request.setAttribute("searchQuery", searchQuery);
        request.setAttribute("selectedStatus", statusFilter);
        request.setAttribute("selectedSort", sortBy);

        String errorCode = request.getParameter("error");
        if ("not_found".equals(errorCode)) {
            request.setAttribute("errorMessage", "The requested result record was not found.");
        } else if ("select_exam".equals(errorCode)) {
            request.setAttribute("errorMessage", "Please select a specific examination before exporting CSV results.");
        } else if ("db_error".equals(errorCode)) {
            request.setAttribute("errorMessage", "Unable to load results due to a database error.");
        }

        try {
            List<Exam> allExams = examService.listExams("", "");
            ResultsPage resultsPage = analyticsService.getResultsPage(
                    selectedExamId, searchQuery, statusFilter, sortBy, page);
            request.setAttribute("allExams", allExams);
            request.setAttribute("resultsPage", resultsPage);
        } catch (SQLException ex) {
            System.err.println("[AdminResultsServlet] Database error loading results: " + ex.getMessage());
            request.setAttribute("errorMessage", "Unable to load examination results due to a database error.");
            request.setAttribute("allExams", List.of());
        }

        request.getRequestDispatcher(RESULTS_VIEW).forward(request, response);
    }

    private static boolean isDetailRequest(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        if (servletPath != null && servletPath.endsWith("/view")) {
            return true;
        }
        String uri = request.getRequestURI();
        return uri != null && uri.endsWith("/view");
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
