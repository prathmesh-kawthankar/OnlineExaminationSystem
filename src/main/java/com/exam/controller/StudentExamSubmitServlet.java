package com.exam.controller;

import com.exam.dao.StudentExamDAO.FinalizeOutcome;
import com.exam.dao.StudentExamDAO.FinalizeStatus;
import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.model.ExamAttempt;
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
 * Handles exam submission confirmation (GET /confirm), final submission (POST /submit),
 * and post-submission confirmation display (GET /submitted).
 */
@WebServlet(
        name = "StudentExamSubmitServlet",
        urlPatterns = {"/student/exam/confirm", "/student/exam/submit", "/student/exam/submitted"})
public class StudentExamSubmitServlet extends HttpServlet {

    private static final String CONFIRM_VIEW = "/WEB-INF/views/student/exam-confirm.jsp";
    private static final String SUBMITTED_VIEW = "/WEB-INF/views/student/exam-submitted.jsp";
    private static final String EXAMS_PATH = "/student/exams";
    private static final String TAKE_PATH = "/student/exam/take";
    private static final String SUBMITTED_PATH = "/student/exam/submitted";
    private static final String LOGIN_PATH = "/student/login";

    private final StudentExamService studentExamService;

    public StudentExamSubmitServlet() {
        this(new StudentExamService());
    }

    public StudentExamSubmitServlet(StudentExamService studentExamService) {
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

        int attemptId = parsePositiveInt(request.getParameter("attemptId"));
        if (attemptId <= 0) {
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
            return;
        }

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        request.setAttribute("studentFullName", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME));
        request.setAttribute("studentUsername", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME));

        String path = resolvePath(request);
        try {
            if (path.endsWith("/submitted")) {
                Optional<ExamAttempt> attemptOpt = studentExamService.getAttemptForStudent(attemptId, studentId);
                if (attemptOpt.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
                    return;
                }
                ExamAttempt attempt = attemptOpt.get();
                if (!attempt.isFinalized()) {
                    response.sendRedirect(request.getContextPath() + TAKE_PATH + "?attemptId=" + attemptId);
                    return;
                }
                int answeredCount = studentExamService.countAnsweredQuestions(attemptId);
                request.setAttribute("attempt", attempt);
                request.setAttribute("answeredCount", answeredCount);
                request.getRequestDispatcher(SUBMITTED_VIEW).forward(request, response);
                return;
            }

            // /student/exam/confirm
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

            int totalQuestions = data.questions().size();
            int answeredCount = data.savedAnswers().size();
            int unansweredCount = Math.max(0, totalQuestions - answeredCount);

            request.setAttribute("examSession", data);
            request.setAttribute("totalQuestions", totalQuestions);
            request.setAttribute("answeredCount", answeredCount);
            request.setAttribute("unansweredCount", unansweredCount);
            request.getRequestDispatcher(CONFIRM_VIEW).forward(request, response);
        } catch (SQLException ex) {
            System.err.println("[StudentExamSubmitServlet] Database error: " + ex.getMessage());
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

        int attemptId = parsePositiveInt(request.getParameter("attemptId"));
        if (attemptId <= 0) {
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
            return;
        }

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        try {
            FinalizeOutcome outcome = studentExamService.submitAttempt(attemptId, studentId, null, null);
            if (outcome.status() == FinalizeStatus.NOT_FOUND) {
                response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
                return;
            }
            response.sendRedirect(request.getContextPath() + SUBMITTED_PATH + "?attemptId=" + attemptId);
        } catch (SQLException ex) {
            System.err.println("[StudentExamSubmitServlet] Database error submitting attempt: " + ex.getMessage());
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_eligible");
        }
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
