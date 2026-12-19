package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.service.ExamService;
import com.exam.service.ExamService.OperationResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Objects;

/**
 * Handles POST-only exam lifecycle transitions (publish, unpublish, close) and safe draft deletion.
 */
@WebServlet(
        name = "AdminExamActionServlet",
        urlPatterns = {"/admin/exams/publish", "/admin/exams/unpublish", "/admin/exams/close", "/admin/exams/delete"})
public class AdminExamActionServlet extends HttpServlet {

    private static final String LIST_PATH = "/admin/exams";
    private static final String VIEW_PATH = "/admin/exams/view";
    private static final String LOGIN_PATH = "/admin/login";

    private final ExamService examService;

    public AdminExamActionServlet() {
        this(new ExamService());
    }

    public AdminExamActionServlet(ExamService examService) {
        this.examService = Objects.requireNonNull(examService, "examService must not be null");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!AdminAuthFilter.isAuthenticatedAdmin(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        int examId = parsePositiveInt(request.getParameter("id"));
        if (examId <= 0) {
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
            return;
        }

        String path = resolvePath(request);
        boolean returnToDetail = "detail".equals(request.getParameter("from"));
        OperationResult result;

        if (path.endsWith("/publish")) {
            result = examService.publishExam(examId);
        } else if (path.endsWith("/unpublish")) {
            result = examService.unpublishExam(examId);
        } else if (path.endsWith("/close")) {
            result = examService.closeExam(examId);
        } else {
            result = examService.deleteDraftExam(examId);
        }

        String query = switch (result.status()) {
            case PUBLISHED -> "published=1";
            case UNPUBLISHED -> "unpublished=1";
            case CLOSED -> "closed=1";
            case DELETED -> "deleted=1";
            case NOT_FOUND -> "error=not_found";
            case INVALID_STATE -> (result.message() != null && result.message().contains("at least one question"))
                    ? "error=no_questions"
                    : "error=invalid_state";
            default -> "error=db_error";
        };

        if (returnToDetail && !path.endsWith("/delete")) {
            response.sendRedirect(request.getContextPath() + VIEW_PATH + "?id=" + examId + "&" + query);
        } else {
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?" + query);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + LIST_PATH);
    }

    private static String resolvePath(HttpServletRequest request) {
        if (request.getServletPath() != null && !request.getServletPath().isEmpty()) {
            return request.getServletPath();
        }
        return request.getRequestURI() == null ? "" : request.getRequestURI();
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
