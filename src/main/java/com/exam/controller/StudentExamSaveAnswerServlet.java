package com.exam.controller;

import com.exam.dao.StudentExamDAO.SaveAnswerStatus;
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
 * Lightweight AJAX endpoint that persists selected MCQ answers immediately on selection.
 */
@WebServlet(name = "StudentExamSaveAnswerServlet", urlPatterns = {"/student/exam/save-answer"})
public class StudentExamSaveAnswerServlet extends HttpServlet {

    private final StudentExamService studentExamService;

    public StudentExamSaveAnswerServlet() {
        this(new StudentExamService());
    }

    public StudentExamSaveAnswerServlet(StudentExamService studentExamService) {
        this.studentExamService = Objects.requireNonNull(studentExamService, "studentExamService must not be null");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        AdminAuthFilter.applyNoCacheHeaders(response);
        response.setContentType("application/json; charset=UTF-8");

        HttpSession session = request.getSession(false);
        if (!StudentAuthFilter.isAuthenticatedStudent(session)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"status\":\"UNAUTHORIZED\"}");
            return;
        }

        int attemptId = parsePositiveInt(request.getParameter("attemptId"));
        int questionId = parsePositiveInt(request.getParameter("questionId"));
        String selectedOption = request.getParameter("selectedOption");
        if (attemptId <= 0 || questionId <= 0) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"status\":\"INVALID_REQUEST\"}");
            return;
        }

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        try {
            SaveAnswerStatus status = studentExamService.saveAnswer(attemptId, studentId, questionId, selectedOption);
            int httpCode = switch (status) {
                case SAVED -> HttpServletResponse.SC_OK;
                case NOT_FOUND -> HttpServletResponse.SC_NOT_FOUND;
                case ALREADY_SUBMITTED, EXPIRED -> HttpServletResponse.SC_CONFLICT;
                case INVALID_QUESTION -> HttpServletResponse.SC_BAD_REQUEST;
            };
            response.setStatus(httpCode);
            response.getWriter().write("{\"status\":\"" + status.name() + "\"}");
        } catch (SQLException ex) {
            System.err.println("[StudentExamSaveAnswerServlet] Database error: " + ex.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"status\":\"DATABASE_ERROR\"}");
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
