package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Exam;
import com.exam.model.Question;
import com.exam.service.ExamService;
import com.exam.service.ExamService.OperationResult;
import com.exam.service.ExamService.OperationStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Handles creating DRAFT exams (with optional initial question selection) and editing DRAFT exams.
 */
@WebServlet(name = "AdminExamFormServlet", urlPatterns = {"/admin/exams/create", "/admin/exams/edit"})
public class AdminExamFormServlet extends HttpServlet {

    private static final String FORM_VIEW = "/WEB-INF/views/admin/exam-form.jsp";
    private static final String LIST_PATH = "/admin/exams";
    private static final String VIEW_PATH = "/admin/exams/view";
    private static final String LOGIN_PATH = "/admin/login";
    private static final DateTimeFormatter HTML_DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final ExamService examService;

    public AdminExamFormServlet() {
        this(new ExamService());
    }

    public AdminExamFormServlet(ExamService examService) {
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

        if (isEditRequest(request)) {
            int examId = parsePositiveInt(request.getParameter("id"));
            if (examId <= 0) {
                response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
                return;
            }
            try {
                Optional<Exam> existingOpt = examService.getExamById(examId);
                if (existingOpt.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
                    return;
                }
                Exam exam = existingOpt.get();
                if (!exam.isDraft() || exam.getAttemptCount() > 0) {
                    response.sendRedirect(request.getContextPath() + VIEW_PATH + "?id=" + examId + "&error=locked");
                    return;
                }
                request.setAttribute("editMode", Boolean.TRUE);
                request.setAttribute("exam", exam);
            } catch (SQLException ex) {
                System.err.println("[AdminExamFormServlet] Error loading exam: " + ex.getMessage());
                response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=db_error");
                return;
            }
        } else {
            Exam draft = new Exam();
            LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
            draft.setStartTime(now.plusHours(1));
            draft.setEndTime(now.plusHours(3));
            request.setAttribute("editMode", Boolean.FALSE);
            request.setAttribute("exam", draft);
            loadActiveQuestionsSafely(request);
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
        int examId = parsePositiveInt(request.getParameter("id"));
        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String category = request.getParameter("category");
        String instructions = request.getParameter("instructions");
        String durationRaw = request.getParameter("durationMinutes");
        String startTimeRaw = request.getParameter("startTime");
        String endTimeRaw = request.getParameter("endTime");
        String marksPerQuestionRaw = request.getParameter("marksPerQuestion");
        String negativeMarksRaw = request.getParameter("negativeMarks");
        List<Integer> selectedQuestionIds = parseQuestionIds(request.getParameterValues("questionIds"));

        OperationResult result = editMode
                ? examService.updateExam(
                        examId, title, description, category, instructions,
                        durationRaw, startTimeRaw, endTimeRaw, marksPerQuestionRaw, negativeMarksRaw)
                : examService.createExam(
                        title, description, category, instructions,
                        durationRaw, startTimeRaw, endTimeRaw, marksPerQuestionRaw, negativeMarksRaw,
                        selectedQuestionIds);

        if (result.isSuccess()) {
            String flag = editMode ? "&updated=1" : "&created=1";
            response.sendRedirect(request.getContextPath() + VIEW_PATH + "?id=" + result.examId() + flag);
            return;
        }

        if (result.status() == OperationStatus.NOT_FOUND) {
            response.sendRedirect(request.getContextPath() + LIST_PATH + "?error=not_found");
            return;
        }

        Exam draft = buildDraftExam(
                examId, title, description, category, instructions,
                durationRaw, startTimeRaw, endTimeRaw, marksPerQuestionRaw, negativeMarksRaw);

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));
        request.setAttribute("editMode", Boolean.valueOf(editMode));
        request.setAttribute("exam", draft);
        request.setAttribute("selectedQuestionIds", selectedQuestionIds);
        request.setAttribute("errorMessage", result.message());
        if (!editMode) {
            loadActiveQuestionsSafely(request);
        }

        request.getRequestDispatcher(FORM_VIEW).forward(request, response);
    }

    private void loadActiveQuestionsSafely(HttpServletRequest request) {
        try {
            List<Question> activeQuestions = examService.getAvailableQuestionsForExam(0, "", "");
            request.setAttribute("availableQuestions", activeQuestions);
        } catch (SQLException ex) {
            request.setAttribute("availableQuestions", List.of());
        }
    }

    private static boolean isEditRequest(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        if (servletPath != null && servletPath.endsWith("/edit")) {
            return true;
        }
        String uri = request.getRequestURI();
        return uri != null && uri.endsWith("/edit");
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

    private static Exam buildDraftExam(int examId,
                                       String title,
                                       String description,
                                       String category,
                                       String instructions,
                                       String durationRaw,
                                       String startTimeRaw,
                                       String endTimeRaw,
                                       String marksPerQuestionRaw,
                                       String negativeMarksRaw) {
        Exam exam = new Exam();
        exam.setId(Math.max(0, examId));
        exam.setTitle(title == null ? "" : title.trim());
        exam.setDescription(description == null ? "" : description.trim());
        exam.setCategory(category == null ? "" : category.trim());
        exam.setInstructions(instructions == null ? "" : instructions.trim());
        int dur = parsePositiveInt(durationRaw);
        exam.setDurationMinutes(dur > 0 ? dur : 30);
        try {
            if (startTimeRaw != null && !startTimeRaw.isBlank()) {
                exam.setStartTime(LocalDateTime.parse(startTimeRaw.trim(), HTML_DT_FMT));
            }
        } catch (DateTimeParseException ignored) {
            // Keep null on parse error so user re-enters.
        }
        try {
            if (endTimeRaw != null && !endTimeRaw.isBlank()) {
                exam.setEndTime(LocalDateTime.parse(endTimeRaw.trim(), HTML_DT_FMT));
            }
        } catch (DateTimeParseException ignored) {
            // Keep null on parse error so user re-enters.
        }
        try {
            if (marksPerQuestionRaw != null && !marksPerQuestionRaw.isBlank()) {
                exam.setMarksPerQuestion(new BigDecimal(marksPerQuestionRaw.trim()));
            }
        } catch (NumberFormatException ignored) {
            // Keep null.
        }
        try {
            if (negativeMarksRaw != null && !negativeMarksRaw.isBlank()) {
                exam.setNegativeMarks(new BigDecimal(negativeMarksRaw.trim()));
            }
        } catch (NumberFormatException ignored) {
            // Keep ZERO default.
        }
        return exam;
    }
}
