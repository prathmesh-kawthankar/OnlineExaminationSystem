package com.exam.controller;

import com.exam.dao.StudentExamDAO.SaveAnswerStatus;
import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.service.StudentExamService;
import com.exam.service.StudentExamService.ExamSessionData;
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
 * Renders the active student examination interface (GET) and saves answers with PRG navigation (POST).
 */
@WebServlet(name = "StudentExamTakeServlet", urlPatterns = {"/student/exam/take"})
public class StudentExamTakeServlet extends HttpServlet {

    private static final String TAKE_VIEW = "/WEB-INF/views/student/exam-take.jsp";
    private static final String EXAMS_PATH = "/student/exams";
    private static final String TAKE_PATH = "/student/exam/take";
    private static final String CONFIRM_PATH = "/student/exam/confirm";
    private static final String SUBMITTED_PATH = "/student/exam/submitted";
    private static final String LOGIN_PATH = "/student/login";

    private final StudentExamService studentExamService;

    public StudentExamTakeServlet() {
        this(new StudentExamService());
    }

    public StudentExamTakeServlet(StudentExamService studentExamService) {
        this.studentExamService = Objects.requireNonNull(studentExamService, "studentExamService must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!StudentAuthFilter.isAuthenticatedStudent(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        int attemptId = parsePositiveInt(request.getParameter("attemptId"), -1);
        if (attemptId <= 0) {
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
            return;
        }

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        try {
            Optional<ExamSessionData> sessionDataOpt = studentExamService.loadExamSession(attemptId, studentId);
            if (sessionDataOpt.isEmpty()) {
                response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
                return;
            }
            ExamSessionData data = sessionDataOpt.get();
            if (data.attempt().isFinalized()) {
                response.sendRedirect(request.getContextPath() + SUBMITTED_PATH + "?attemptId=" + attemptId);
                return;
            }
            if (data.questions().isEmpty()) {
                response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_eligible");
                return;
            }

            int totalQuestions = data.questions().size();
            int currentIdx = Math.max(1, Math.min(parsePositiveInt(request.getParameter("q"), 1), totalQuestions));

            request.setAttribute("studentFullName", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME));
            request.setAttribute("studentUsername", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME));
            request.setAttribute("examSession", data);
            request.setAttribute("currentIndex", currentIdx);
            request.setAttribute("currentQuestion", data.questions().get(currentIdx - 1));
            request.getRequestDispatcher(TAKE_VIEW).forward(request, response);
        } catch (SQLException ex) {
            System.err.println("[StudentExamTakeServlet] Database error loading exam: " + ex.getMessage());
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_eligible");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!StudentAuthFilter.isAuthenticatedStudent(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        int attemptId = parsePositiveInt(request.getParameter("attemptId"), -1);
        int questionId = parsePositiveInt(request.getParameter("questionId"), -1);
        int currentIndex = parsePositiveInt(request.getParameter("currentIndex"), 1);
        String selectedOption = request.getParameter("selectedOption");
        String nav = resolveNavAction(request);

        if (attemptId <= 0) {
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
            return;
        }

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        try {
            if ("timeout".equals(nav)) {
                studentExamService.submitAttempt(attemptId, studentId,
                        questionId > 0 ? questionId : null, selectedOption);
                response.sendRedirect(request.getContextPath() + SUBMITTED_PATH + "?attemptId=" + attemptId);
                return;
            }

            if (questionId > 0) {
                SaveAnswerStatus saveStatus = studentExamService.saveAnswer(
                        attemptId, studentId, questionId, selectedOption);
                if (saveStatus == SaveAnswerStatus.NOT_FOUND) {
                    response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
                    return;
                }
                if (saveStatus == SaveAnswerStatus.ALREADY_SUBMITTED || saveStatus == SaveAnswerStatus.EXPIRED) {
                    response.sendRedirect(request.getContextPath() + SUBMITTED_PATH + "?attemptId=" + attemptId);
                    return;
                }
            }

            if ("review".equals(nav)) {
                response.sendRedirect(request.getContextPath() + CONFIRM_PATH + "?attemptId=" + attemptId);
                return;
            }

            int targetIndex = resolveTargetIndex(nav, currentIndex);
            response.sendRedirect(
                    request.getContextPath() + TAKE_PATH + "?attemptId=" + attemptId + "&q=" + targetIndex);
        } catch (SQLException ex) {
            System.err.println("[StudentExamTakeServlet] Database error saving answer: " + ex.getMessage());
            response.sendRedirect(
                    request.getContextPath() + TAKE_PATH + "?attemptId=" + attemptId + "&q=" + currentIndex);
        }
    }

    private static String resolveNavAction(HttpServletRequest request) {
        String[] values = request.getParameterValues("nav");
        if (values != null && values.length > 0) {
            for (String candidate : values) {
                if (candidate != null) {
                    String trimmed = candidate.trim();
                    if (!trimmed.isEmpty() && !"save".equals(trimmed)) {
                        return trimmed;
                    }
                }
            }
        }
        String single = request.getParameter("nav");
        return single == null || single.isBlank() ? "save" : single.trim();
    }

    private static int resolveTargetIndex(String nav, int currentIndex) {
        if ("prev".equals(nav)) {
            return Math.max(1, currentIndex - 1);
        }
        if ("next".equals(nav)) {
            return currentIndex + 1;
        }
        if (nav.startsWith("jump:")) {
            int jumpTo = parsePositiveInt(nav.substring(5), currentIndex);
            return Math.max(1, jumpTo);
        }
        return Math.max(1, currentIndex);
    }

    private static int parsePositiveInt(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : defaultValue;
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }
}
