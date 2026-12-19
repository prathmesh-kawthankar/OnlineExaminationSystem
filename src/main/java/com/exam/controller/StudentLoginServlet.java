package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.model.Student;
import com.exam.service.StudentService;
import com.exam.service.StudentService.AuthResult;
import com.exam.util.CsrfTokenUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Objects;

/**
 * Handles displaying the student login form (GET) and authenticating students (POST).
 */
@WebServlet(name = "StudentLoginServlet", urlPatterns = {"/student/login"})
public class StudentLoginServlet extends HttpServlet {

    private static final String LOGIN_VIEW = "/WEB-INF/views/student/login.jsp";
    private static final String DASHBOARD_PATH = "/student/dashboard";
    private static final int SESSION_TIMEOUT_SECONDS = 30 * 60;

    private final StudentService studentService;

    public StudentLoginServlet() {
        this(new StudentService());
    }

    public StudentLoginServlet(StudentService studentService) {
        this.studentService = Objects.requireNonNull(studentService, "studentService must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession existingSession = request.getSession(false);
        if (StudentAuthFilter.isAuthenticatedStudent(existingSession)) {
            request.setAttribute("alreadySignedInStudent",
                    existingSession.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME));
        }

        if ("1".equals(request.getParameter("registered"))) {
            request.setAttribute("registrationSuccess", Boolean.TRUE);
        }
        if ("1".equals(request.getParameter("logout"))) {
            request.setAttribute("logoutSuccess", Boolean.TRUE);
        }

        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        AdminAuthFilter.applyNoCacheHeaders(response);

        String identifier = request.getParameter("identifier");
        String password = request.getParameter("password");

        AuthResult result = studentService.authenticate(identifier, password);
        if (!result.isSuccess()) {
            request.setAttribute("errorMessage", result.message());
            request.setAttribute("enteredIdentifier", identifier == null ? "" : identifier.trim());
            request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
            return;
        }

        // Prevent session fixation while avoiding disruption to an existing admin session if present.
        HttpSession existingSession = request.getSession(false);
        HttpSession activeSession;
        if (existingSession != null) {
            if (AdminAuthFilter.isAuthenticatedAdmin(existingSession)) {
                request.changeSessionId();
                activeSession = existingSession;
            } else {
                existingSession.invalidate();
                activeSession = request.getSession(true);
            }
        } else {
            activeSession = request.getSession(true);
        }

        Student student = result.student();
        activeSession.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);
        activeSession.setAttribute(StudentAuthFilter.SESSION_STUDENT_ID, student.getId());
        activeSession.setAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME, student.getUsername());
        activeSession.setAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME, student.getFullName());
        CsrfTokenUtil.getOrCreateToken(activeSession);

        // POST-Redirect-GET after successful login.
        response.sendRedirect(request.getContextPath() + DASHBOARD_PATH);
    }
}
