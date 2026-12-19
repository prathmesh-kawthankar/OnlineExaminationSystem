package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Question;
import com.exam.service.QuestionService;
import com.exam.service.QuestionService.OperationResult;
import com.exam.service.QuestionService.OperationStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Handles displaying and submitting Add Question and Edit Question forms for administrators.
 */
@WebServlet(name = "AdminQuestionFormServlet", urlPatterns = {"/admin/questions/add", "/admin/questions/edit"})
public class AdminQuestionFormServlet extends HttpServlet {

    private static final String FORM_VIEW = "/WEB-INF/views/admin/question-form.jsp";
    private static final String LIST_PATH = "/admin/questions";
    private static final String LOGIN_PATH = "/admin/login";

    private final QuestionService questionService;

    public AdminQuestionFormServlet() {
        this(new QuestionService());
    }

    public AdminQuestionFormServlet(QuestionService questionService) {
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

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));

        if (isEditRequest(request)) {
            int questionId = parsePositiveInt(request.getParameter("id"));
            if (questionId <= 0) {
                response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
                return;
            }
            try {
                Optional<Question> existingOpt = questionService.getQuestionById(questionId);
                if (existingOpt.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
                    return;
                }
                Question existing = existingOpt.get();
                request.setAttribute("editMode", Boolean.TRUE);
                request.setAttribute("question", existing);
                request.setAttribute("inUseWarning", Boolean.valueOf(existing.isReferencedInExamOrAttempt()));
            } catch (SQLException ex) {
                System.err.println("[AdminQuestionFormServlet] Error loading question: " + ex.getMessage());
                response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=db_error");
                return;
            }
        } else {
            request.setAttribute("editMode", Boolean.FALSE);
            request.setAttribute("question", new Question());
        }

        request.getRequestDispatcher(FORM_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!AdminAuthFilter.isAuthenticatedAdmin(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        boolean editMode = isEditRequest(request);
        int questionId = parsePositiveInt(request.getParameter("id"));
        String questionText = request.getParameter("questionText");
        String optionA = request.getParameter("optionA");
        String optionB = request.getParameter("optionB");
        String optionC = request.getParameter("optionC");
        String optionD = request.getParameter("optionD");
        String correctOption = request.getParameter("correctOption");
        String marksRaw = request.getParameter("marks");
        String category = request.getParameter("category");
        String difficulty = request.getParameter("difficulty");

        OperationResult result = editMode
                ? questionService.updateQuestion(
                        questionId, questionText, optionA, optionB, optionC, optionD,
                        correctOption, marksRaw, category, difficulty)
                : questionService.createQuestion(
                        questionText, optionA, optionB, optionC, optionD,
                        correctOption, marksRaw, category, difficulty);

        if (result.isSuccess()) {
            String queryParam = switch (result.status()) {
                case CREATED -> "created=1";
                case VERSIONED_NEW_QUESTION -> "versioned=1";
                default -> "updated=1";
            };
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?" + queryParam);
            return;
        }

        if (result.status() == OperationStatus.NOT_FOUND) {
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
            return;
        }

        Question draft = buildDraftQuestion(
                questionId, questionText, optionA, optionB, optionC, optionD,
                correctOption, marksRaw, category, difficulty);

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));
        request.setAttribute("editMode", Boolean.valueOf(editMode));
        request.setAttribute("question", draft);
        request.setAttribute("errorMessage", result.message());
        request.getRequestDispatcher(FORM_VIEW).forward(request, response);
    }

    private static boolean isEditRequest(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        if (servletPath != null && servletPath.endsWith("/edit")) {
            return true;
        }
        String uri = request.getRequestURI();
        return uri != null && uri.endsWith("/edit");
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

    private static Question buildDraftQuestion(int id,
                                               String questionText,
                                               String optionA,
                                               String optionB,
                                               String optionC,
                                               String optionD,
                                               String correctOption,
                                               String marksRaw,
                                               String category,
                                               String difficulty) {
        Question q = new Question();
        q.setId(Math.max(0, id));
        q.setQuestionText(questionText == null ? "" : questionText.trim());
        q.setOptionA(optionA == null ? "" : optionA.trim());
        q.setOptionB(optionB == null ? "" : optionB.trim());
        q.setOptionC(optionC == null ? "" : optionC.trim());
        q.setOptionD(optionD == null ? "" : optionD.trim());
        q.setCorrectOption(correctOption == null ? "" : correctOption.trim());
        q.setCategory(category == null ? "" : category.trim());
        q.setDifficulty(difficulty == null || difficulty.isBlank() ? "MEDIUM" : difficulty.trim());
        try {
            q.setMarks(marksRaw == null || marksRaw.isBlank() ? 1 : Integer.parseInt(marksRaw.trim()));
        } catch (NumberFormatException ex) {
            q.setMarks(1);
        }
        return q;
    }
}
