package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.util.CsrfTokenUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Handles secure student logout via POST and redirects to student login.
 */
@WebServlet(name = "StudentLogoutServlet", urlPatterns = {"/student/logout"})
public class StudentLogoutServlet extends HttpServlet {

    private static final String LOGIN_LOGOUT_REDIRECT = "/student/login?logout=1";
    private static final String DASHBOARD_PATH = "/student/dashboard";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (session != null) {
            if (AdminAuthFilter.isAuthenticatedAdmin(session)) {
                session.removeAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
                session.removeAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME);
                session.removeAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME);
                session.removeAttribute(CsrfTokenUtil.SESSION_CSRF_TOKEN);
                CsrfTokenUtil.getOrCreateToken(session);
                request.changeSessionId();
            } else {
                session.invalidate();
            }
        }

        response.sendRedirect(request.getContextPath() + LOGIN_LOGOUT_REDIRECT);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        response.sendRedirect(request.getContextPath() + DASHBOARD_PATH);
    }
}
