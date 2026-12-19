package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.service.ExamService;
import com.exam.service.QuestionService;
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
 * Displays exam details, assigned questions, lifecycle controls, and available question assignment UI.
 */
@WebServlet(name = "AdminExamDetailServlet", urlPatterns = {"/admin/exams/view"})
public class AdminExamDetailServlet extends HttpServlet {

    private static final String DETAIL_VIEW = "/WEB-INF/views/admin/exam-detail.jsp";
    private static final String LIST_PATH = "/admin/exams";
    private static final String LOGIN_PATH = "/admin/login";

    private final ExamService examService;
    private final QuestionService questionService;

    public AdminExamDetailServlet() {
        this(new ExamService(), new QuestionService());
    }

    public AdminExamDetailServlet(ExamService examService, QuestionService questionService) {
        this.examService = Objects.requireNonNull(examService, "examService must not be null");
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

        int examId = parsePositiveInt(request.getParameter("id"));
        if (examId <= 0) {
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
            return;
        }

        String qSearch = request.getParameter("q") == null ? "" : request.getParameter("q").trim();
        String qCategory = request.getParameter("category") == null ? "" : request.getParameter("category").trim();

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));
        request.setAttribute("questionSearch", qSearch);
        request.setAttribute("selectedCategory", qCategory);
        applyFlashMessages(request);

        try {
            Optional<Exam> examOpt = examService.getExamById(examId);
            if (examOpt.isEmpty()) {
                response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
                return;
            }
            Exam exam = examOpt.get();
            List<Question> assignedQuestions = examService.getAssignedQuestions(examId);
            List<Question> availableQuestions = exam.isDraft() && exam.getAttemptCount() == 0
                    ? examService.getAvailableQuestionsForExam(examId, qSearch, qCategory)
                    : List.of();
            List<String> categories = questionService.getQuestionsPage("", "", "", false, 1, 1).categories();

            request.setAttribute("exam", exam);
            request.setAttribute("assignedQuestions", assignedQuestions);
            request.setAttribute("availableQuestions", availableQuestions);
            request.setAttribute("categories", categories);
        } catch (SQLException ex) {
            System.err.println("[AdminExamDetailServlet] Error loading exam details: " + ex.getMessage());
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=db_error");
            return;
        }

        request.getRequestDispatcher(DETAIL_VIEW).forward(request, response);
    }

    private static void applyFlashMessages(HttpServletRequest request) {
        if ("1".equals(request.getParameter("created"))) {
            request.setAttribute("successMessage", "Draft exam created successfully. Assign questions and publish when ready.");
        } else if ("1".equals(request.getParameter("updated"))) {
            request.setAttribute("successMessage", "Exam details updated successfully.");
        } else if ("1".equals(request.getParameter("q_added"))) {
            request.setAttribute("successMessage", "Selected questions added and total marks updated.");
        } else if ("1".equals(request.getParameter("q_removed"))) {
            request.setAttribute("successMessage", "Question removed from exam and total marks recalculated.");
        } else if ("1".equals(request.getParameter("published"))) {
            request.setAttribute("successMessage", "Exam published successfully.");
        } else if ("1".equals(request.getParameter("unpublished"))) {
            request.setAttribute("successMessage", "Exam reverted to DRAFT status.");
        } else if ("1".equals(request.getParameter("closed"))) {
            request.setAttribute("successMessage", "Exam closed.");
        }

        String errorCode = request.getParameter("error");
        if ("locked".equals(errorCode)) {
            request.setAttribute("errorMessage",
                    "This exam cannot be modified because it is not in DRAFT status or already has student attempts.");
        } else if ("no_selection".equals(errorCode)) {
            request.setAttribute("errorMessage", "Please select at least one question to assign.");
        } else if ("no_questions".equals(errorCode)) {
            request.setAttribute("errorMessage", "Add at least one question before publishing this exam.");
        } else if ("invalid_state".equals(errorCode)) {
            request.setAttribute("errorMessage", "Requested action is not valid in the exam's current state.");
        } else if ("db_error".equals(errorCode)) {
            request.setAttribute("errorMessage", "Operation failed due to a database error.");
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
