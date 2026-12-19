package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.model.Admin;
import com.exam.service.AdminService;
import com.exam.service.AdminService.AuthResult;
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
 * Handles displaying the admin login page (GET) and authenticating admin credentials (POST).
 */
@WebServlet(name = "AdminLoginServlet", urlPatterns = {"/admin/login"})
public class AdminLoginServlet extends HttpServlet {

    private static final String LOGIN_VIEW = "/WEB-INF/views/admin/login.jsp";
    private static final String DASHBOARD_PATH = "/admin/dashboard";
    private static final int SESSION_TIMEOUT_SECONDS = 30 * 60;

    private final AdminService adminService;

    public AdminLoginServlet() {
        this(new AdminService());
    }

    public AdminLoginServlet(AdminService adminService) {
        this.adminService = Objects.requireNonNull(adminService, "adminService must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession existingSession = request.getSession(false);
        if (AdminAuthFilter.isAuthenticatedAdmin(existingSession)) {
            request.setAttribute("alreadySignedInAdmin",
                    existingSession.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));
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

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        AuthResult result = adminService.authenticate(username, password);
        if (!result.isSuccess()) {
            request.setAttribute("errorMessage", result.message());
            request.setAttribute("enteredUsername", username == null ? "" : username.trim());
            request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
            return;
        }

        // Prevent session fixation while avoiding disruption to an active student session in another tab.
        HttpSession oldSession = request.getSession(false);
        HttpSession newSession;
        if (oldSession != null) {
            if (StudentAuthFilter.isAuthenticatedStudent(oldSession)) {
                request.changeSessionId();
                newSession = oldSession;
            } else {
                oldSession.invalidate();
                newSession = request.getSession(true);
            }
        } else {
            newSession = request.getSession(true);
        }
        Admin admin = result.admin();
        newSession.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);
        newSession.setAttribute(AdminAuthFilter.SESSION_ADMIN_ID, admin.getId());
        newSession.setAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME, admin.getUsername());
        CsrfTokenUtil.getOrCreateToken(newSession);

        // POST-Redirect-GET after successful login.
        response.sendRedirect(request.getContextPath() + DASHBOARD_PATH);
    }
}
