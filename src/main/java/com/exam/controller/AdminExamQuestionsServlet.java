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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Handles POST-only question assignment and removal for DRAFT exams.
 */
@WebServlet(
        name = "AdminExamQuestionsServlet",
        urlPatterns = {"/admin/exams/questions/add", "/admin/exams/questions/remove"})
public class AdminExamQuestionsServlet extends HttpServlet {

    private static final String LIST_PATH = "/admin/exams";
    private static final String VIEW_PATH = "/admin/exams/view";
    private static final String LOGIN_PATH = "/admin/login";

    private final ExamService examService;

    public AdminExamQuestionsServlet() {
        this(new ExamService());
    }

    public AdminExamQuestionsServlet(ExamService examService) {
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

        int examId = parsePositiveInt(request.getParameter("examId"));
        if (examId <= 0) {
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
            return;
        }

        String path = resolvePath(request);
        if (path.endsWith("/remove")) {
            int questionId = parsePositiveInt(request.getParameter("questionId"));
            OperationResult result = examService.removeQuestion(examId, questionId);
            String query = switch (result.status()) {
                case QUESTIONS_UPDATED -> "q_removed=1";
                case INVALID_STATE -> "error=locked";
                case NOT_FOUND -> "error=not_found";
                default -> "error=db_error";
            };
            response.sendRedirect(request.getContextPath() + VIEW_PATH + "?id=" + examId + "&" + query);
            return;
        }

        List<Integer> questionIds = parseQuestionIds(request.getParameterValues("questionIds"));
        if (questionIds.isEmpty()) {
            response.sendRedirect(request.getContextPath() + VIEW_PATH + "?id=" + examId + "&error=no_selection");
            return;
        }

        OperationResult result = examService.assignQuestions(examId, questionIds);
        String query = switch (result.status()) {
            case QUESTIONS_UPDATED -> "q_added=1";
            case INVALID_STATE -> "error=locked";
            case VALIDATION_ERROR -> "error=no_selection";
            case NOT_FOUND -> "error=not_found";
            default -> "error=db_error";
        };
        response.sendRedirect(request.getContextPath() + VIEW_PATH + "?id=" + examId + "&" + query);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int examId = parsePositiveInt(request.getParameter("examId"));
        if (examId > 0) {
            response.sendRedirect(request.getContextPath() + VIEW_PATH + "?id=" + examId);
        } else {
            response.sendRedirect(request.getContextPath() + LIST_PATH);
        }
    }

    private static String resolvePath(HttpServletRequest request) {
        if (request.getServletPath() != null && !request.getServletPath().isEmpty()) {
            return request.getServletPath();
        }
        return request.getRequestURI() == null ? "" : request.getRequestURI();
    }

    private static List<Integer> parseQuestionIds(String[] values) {
        List<Integer> ids = new ArrayList<>();
        if (values == null) {
            return ids;
        }
        for (String val : values) {
            int parsed = parsePositiveInt(val);
            if (parsed > 0) {
                ids.add(parsed);
            }
        }
        return ids;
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
