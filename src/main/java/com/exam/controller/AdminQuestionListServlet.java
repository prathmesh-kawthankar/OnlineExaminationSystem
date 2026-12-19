package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.service.QuestionService;
import com.exam.service.QuestionService.QuestionPage;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Displays paginated, searchable, filterable Question Bank records for authenticated admins.
 */
@WebServlet(name = "AdminQuestionListServlet", urlPatterns = {"/admin/questions"})
public class AdminQuestionListServlet extends HttpServlet {

    private static final String QUESTIONS_VIEW = "/WEB-INF/views/admin/questions.jsp";
    private static final String LOGIN_PATH = "/admin/login";

    private final QuestionService questionService;

    public AdminQuestionListServlet() {
        this(new QuestionService());
    }

    public AdminQuestionListServlet(QuestionService questionService) {
        this.questionService = Objects.requireNonNull(questionService, "questionService must not be null");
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

        String searchQuery = trimParam(request.getParameter("q"));
        String category = trimParam(request.getParameter("category"));
        String difficulty = trimParam(request.getParameter("difficulty"));
        boolean includeArchived = "1".equals(request.getParameter("archived"))
                || "true".equalsIgnoreCase(request.getParameter("archived"));
        int page = parsePositiveInt(request.getParameter("page"), 1);

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));
        request.setAttribute("searchQuery", searchQuery);
        request.setAttribute("selectedCategory", category);
        request.setAttribute("selectedDifficulty", difficulty);
        request.setAttribute("includeArchived", includeArchived);

        applyStatusFlashMessages(request);

        try {
            QuestionPage questionPage = questionService.getQuestionsPage(
                    searchQuery, category, difficulty, includeArchived, page, QuestionService.DEFAULT_PAGE_SIZE);
            request.setAttribute("questionPage", questionPage);
        } catch (SQLException ex) {
            System.err.println("[AdminQuestionListServlet] Database error loading questions: " + ex.getMessage());
            request.setAttribute("errorMessage", "Unable to load questions due to a database error.");
        }

        request.getRequestDispatcher(QUESTIONS_VIEW).forward(request, response);
    }

    private static void applyStatusFlashMessages(HttpServletRequest request) {
        if ("1".equals(request.getParameter("created"))) {
            request.setAttribute("successMessage", "Question added to the question bank successfully.");
        } else if ("1".equals(request.getParameter("updated"))) {
            request.setAttribute("successMessage", "Question updated successfully.");
        } else if ("1".equals(request.getParameter("versioned"))) {
            request.setAttribute("warningMessage",
                    "The original question is linked to an exam or historical attempt, so it was archived to preserve exam integrity and your edits were saved as a new active question.");
        } else if ("1".equals(request.getParameter("deleted"))) {
            request.setAttribute("successMessage", "Question deleted permanently.");
        } else if ("1".equals(request.getParameter("archived"))) {
            request.setAttribute("successMessage", "Question archived. Historical exam records remain intact.");
        } else if ("1".equals(request.getParameter("restored"))) {
            request.setAttribute("successMessage", "Question restored to active question bank.");
        }

        String errorCode = request.getParameter("error");
        if ("not_found".equals(errorCode)) {
            request.setAttribute("errorMessage", "The requested question could not be found.");
        } else if ("in_use".equals(errorCode)) {
            request.setAttribute("errorMessage",
                    "Cannot delete this question because it is linked to an exam or historical student answers. Archive it instead to preserve exam history.");
        } else if ("db_error".equals(errorCode)) {
            request.setAttribute("errorMessage", "Operation failed due to a database error. Please try again.");
        }
    }

    private static String trimParam(String value) {
        return value == null ? "" : value.trim();
    }

    private static int parsePositiveInt(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }
}
