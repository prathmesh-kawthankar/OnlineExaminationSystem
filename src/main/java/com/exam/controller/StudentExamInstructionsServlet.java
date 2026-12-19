package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.service.StudentExamService;
import com.exam.service.StudentExamService.ExamInstructionsData;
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
 * Displays examination rules and instructions before a student starts an attempt.
 */
@WebServlet(name = "StudentExamInstructionsServlet", urlPatterns = {"/student/exams/instructions"})
public class StudentExamInstructionsServlet extends HttpServlet {

    private static final String INSTRUCTIONS_VIEW = "/WEB-INF/views/student/exam-instructions.jsp";
    private static final String EXAMS_PATH = "/student/exams";
    private static final String LOGIN_PATH = "/student/login";

    private final StudentExamService studentExamService;

    public StudentExamInstructionsServlet() {
        this(new StudentExamService());
    }

    public StudentExamInstructionsServlet(StudentExamService studentExamService) {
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

        int examId = parsePositiveInt(request.getParameter("examId"));
        if (examId <= 0) {
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
            return;
        }

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        request.setAttribute("studentFullName", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME));
        request.setAttribute("studentUsername", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME));

        String errorCode = request.getParameter("error");
        if ("confirm_required".equals(errorCode)) {
            request.setAttribute("errorMessage",
                    "Please check the confirmation box before starting the examination.");
        } else if ("not_eligible".equals(errorCode)) {
            request.setAttribute("errorMessage",
                    "This examination is outside its active schedule or is no longer available.");
        }

        try {
            Optional<ExamInstructionsData> dataOpt = studentExamService.getExamInstructions(studentId, examId);
            if (dataOpt.isEmpty()) {
                response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_found");
                return;
            }
            request.setAttribute("instructionsData", dataOpt.get());
        } catch (SQLException ex) {
            System.err.println("[StudentExamInstructionsServlet] Database error: " + ex.getMessage());
            response.sendRedirect(request.getContextPath() + EXAMS_PATH + "?error=not_eligible");
            return;
        }

        request.getRequestDispatcher(INSTRUCTIONS_VIEW).forward(request, response);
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
