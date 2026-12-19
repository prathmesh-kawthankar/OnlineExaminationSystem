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
 * Serves the protected student dashboard view with live published examinations.
 */
@WebServlet(name = "StudentDashboardServlet", urlPatterns = {"/student/dashboard"})
public class StudentDashboardServlet extends HttpServlet {

    private static final String DASHBOARD_VIEW = "/WEB-INF/views/student/dashboard.jsp";
    private static final String LOGIN_PATH = "/student/login";

    private final StudentExamService studentExamService;

    public StudentDashboardServlet() {
        this(new StudentExamService());
    }

    public StudentDashboardServlet(StudentExamService studentExamService) {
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

        try {
            List<AvailableExamEntry> availableExams = studentExamService.getAvailableExams(studentId);
            request.setAttribute("availableExams", availableExams);
        } catch (SQLException ex) {
            System.err.println("[StudentDashboardServlet] Unable to load exams: " + ex.getMessage());
            request.setAttribute("availableExams", List.of());
        }
        request.setAttribute("serverNow", studentExamService.getServerNow());

        request.getRequestDispatcher(DASHBOARD_VIEW).forward(request, response);
    }
}
