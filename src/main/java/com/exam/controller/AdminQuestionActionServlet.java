package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.service.QuestionService;
import com.exam.service.QuestionService.OperationResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Objects;

/**
 * Handles POST-only state changes on questions: delete (when unused), archive, and restore.
 */
@WebServlet(
        name = "AdminQuestionActionServlet",
        urlPatterns = {"/admin/questions/delete", "/admin/questions/archive", "/admin/questions/restore"})
public class AdminQuestionActionServlet extends HttpServlet {

    private static final String LIST_PATH = "/admin/questions";
    private static final String LOGIN_PATH = "/admin/login";

    private final QuestionService questionService;

    public AdminQuestionActionServlet() {
        this(new QuestionService());
    }

    public AdminQuestionActionServlet(QuestionService questionService) {
        this.questionService = Objects.requireNonNull(questionService, "questionService must not be null");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!AdminAuthFilter.isAuthenticatedAdmin(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        int questionId = parsePositiveInt(request.getParameter("id"));
        if (questionId <= 0) {
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
            return;
        }

        String actionPath = resolveActionPath(request);
        OperationResult result;
        if (actionPath.endsWith("/archive")) {
            result = questionService.archiveQuestion(questionId);
        } else if (actionPath.endsWith("/restore")) {
            result = questionService.restoreQuestion(questionId);
        } else {
            result = questionService.deleteQuestion(questionId);
        }

        String redirectParam = switch (result.status()) {
            case DELETED -> "deleted=1";
            case ARCHIVED -> "archived=1";
            case RESTORED -> "restored=1";
            case IN_USE -> "error=in_use";
            case NOT_FOUND -> "error=not_found";
            default -> "error=db_error";
        };

        response.sendRedirect(request.getContextPath() + LIST_PATH + "?" + redirectParam);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + LIST_PATH);
    }

    private static String resolveActionPath(HttpServletRequest request) {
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
