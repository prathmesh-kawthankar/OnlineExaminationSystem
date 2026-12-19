package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.service.StudentService;
import com.exam.service.StudentService.RegistrationResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Objects;

/**
 * Handles displaying the student registration form (GET) and registering new students (POST).
 */
@WebServlet(name = "StudentRegisterServlet", urlPatterns = {"/student/register"})
public class StudentRegisterServlet extends HttpServlet {

    private static final String REGISTER_VIEW = "/WEB-INF/views/student/register.jsp";
    private static final String LOGIN_REGISTERED_REDIRECT = "/student/login?registered=1";
    private static final String DASHBOARD_PATH = "/student/dashboard";

    private final StudentService studentService;

    public StudentRegisterServlet() {
        this(new StudentService());
    }

    public StudentRegisterServlet(StudentService studentService) {
        this.studentService = Objects.requireNonNull(studentService, "studentService must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (StudentAuthFilter.isAuthenticatedStudent(session)) {
            request.setAttribute("alreadySignedInStudent", session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME));
        }

        request.getRequestDispatcher(REGISTER_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        AdminAuthFilter.applyNoCacheHeaders(response);

        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");

        RegistrationResult result = studentService.register(fullName, email, username, password, confirmPassword);
        if (!result.isSuccess()) {
            request.setAttribute("errorMessage", result.message());
            request.setAttribute("enteredFullName", fullName == null ? "" : fullName.trim());
            request.setAttribute("enteredEmail", email == null ? "" : email.trim());
            request.setAttribute("enteredUsername", username == null ? "" : username.trim());
            request.getRequestDispatcher(REGISTER_VIEW).forward(request, response);
            return;
        }

        // POST-Redirect-GET after successful registration.
        response.sendRedirect(request.getContextPath() + LOGIN_REGISTERED_REDIRECT);
    }
}
