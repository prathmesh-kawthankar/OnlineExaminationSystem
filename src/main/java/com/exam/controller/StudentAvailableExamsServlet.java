package com.exam.controller;

import com.exam.dao.StudentExamDAO.AvailableExamEntry;
import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.service.StudentExamService;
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

/**
 * Displays published and currently eligible examinations for authenticated students.
 */
@WebServlet(name = "StudentAvailableExamsServlet", urlPatterns = {"/student/exams"})
public class StudentAvailableExamsServlet extends HttpServlet {

    private static final String EXAMS_VIEW = "/WEB-INF/views/student/exams.jsp";
    private static final String LOGIN_PATH = "/student/login";

    private final StudentExamService studentExamService;

    public StudentAvailableExamsServlet() {
        this(new StudentExamService());
    }

    public StudentAvailableExamsServlet(StudentExamService studentExamService) {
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

        int studentId = (Integer) session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        request.setAttribute("studentFullName", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME));
        request.setAttribute("studentUsername", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME));

        String errorCode = request.getParameter("error");
        if ("not_found".equals(errorCode)) {
            request.setAttribute("errorMessage", "The requested examination or attempt could not be found.");
        } else if ("not_eligible".equals(errorCode)) {
            request.setAttribute("errorMessage", "This examination is not currently available.");
        }

        try {
            List<AvailableExamEntry> availableExams = studentExamService.getAvailableExams(studentId);
            request.setAttribute("availableExams", availableExams);
            request.setAttribute("serverNow", studentExamService.getServerNow());
        } catch (SQLException ex) {
            System.err.println("[StudentAvailableExamsServlet] Database error: " + ex.getMessage());
            request.setAttribute("errorMessage", "Unable to load available examinations due to a database error.");
            request.setAttribute("availableExams", List.of());
            request.setAttribute("serverNow", studentExamService.getServerNow());
        }

        request.getRequestDispatcher(EXAMS_VIEW).forward(request, response);
    }
}
