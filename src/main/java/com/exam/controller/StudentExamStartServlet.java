package com.exam.controller;

import com.exam.dao.StudentExamDAO.StartAttemptOutcome;
import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.service.StudentExamService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Starts a new exam attempt or resumes an active attempt via POST-Redirect-GET.
 */
@WebServlet(name = "StudentExamStartServlet", urlPatterns = {"/student/exams/start"})
public class StudentExamStartServlet extends HttpServlet {

    private static final String EXAMS_PATH = "/student/exams";
    private static final String INSTRUCTIONS_PATH = "/student/exams/instructions";
    private static final String TAKE_PATH = "/student/exam/take";
    private static final String SUBMITTED_PATH = "/student/exam/submitted";
    private static final String LOGIN_PATH = "/student/login";

    private final StudentExamService studentExamService;

    public StudentExamStartServlet() {
        this(new StudentExamService());
    }

    public StudentExamStartServlet(StudentExamService studentExamService) {
        this.studentExamService = Objects.requireNonNull(studentExamService, "studentExamService must not be null");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!StudentAuthFilter.isAuthenticatedStudent(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        int examId = parsePositiveInt(request.getParameter("examId"));
        if (examId <= 0) {
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
            return;
        }

        boolean confirmed = "1".equals(request.getParameter("confirmed"))
                || "true".equalsIgnoreCase(request.getParameter("confirmed"))
                || "on".equalsIgnoreCase(request.getParameter("confirmed"));
        if (!confirmed) {
            response.sendRedirect(request.getContextPath() + INSTRUCTIONS_PATH + "?examId=" + examId + "&error=confirm_required");
            return;
        }

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        try {
            StartAttemptOutcome outcome = studentExamService.startOrResumeExam(studentId, examId, true);
            switch (outcome.status()) {
                case STARTED, RESUMED -> response.sendRedirect(
                        request.getContextPath() + TAKE_PATH + "?attemptId=" + outcome.attempt().getId() + "&q=1");
                case ALREADY_SUBMITTED, EXPIRED -> response.sendRedirect(
                        request.getContextPath() + SUBMITTED_PATH + "?attemptId=" + outcome.attempt().getId());
                default -> response.sendRedirect(
                        request.getContextPath() + INSTRUCTIONS_PATH + "?examId=" + examId + "&error=not_eligible");
            }
        } catch (SQLException ex) {
            System.err.println("[StudentExamStartServlet] Database error starting exam: " + ex.getMessage());
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_eligible");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int examId = parsePositiveInt(request.getParameter("examId"));
        if (examId > 0) {
            response.sendRedirect(request.getContextPath() + INSTRUCTIONS_PATH + "?examId=" + examId);
        } else {
            response.sendRedirect(request.getContextPath() + EXAMS_PATH);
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
