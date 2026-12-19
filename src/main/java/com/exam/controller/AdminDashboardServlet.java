package com.exam.controller;

import com.exam.dao.AdminAnalyticsDAO.DashboardStats;
import com.exam.filter.AdminAuthFilter;
import com.exam.service.AdminAnalyticsService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Serves the protected administrator dashboard view with live database statistics.
 */
@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {

    private static final String DASHBOARD_VIEW = "/WEB-INF/views/admin/dashboard.jsp";
    private static final String LOGIN_PATH = "/admin/login";

    private final AdminAnalyticsService analyticsService;

    public AdminDashboardServlet() {
        this(new AdminAnalyticsService());
    }

    public AdminDashboardServlet(AdminAnalyticsService analyticsService) {
        this.analyticsService = Objects.requireNonNull(analyticsService, "analyticsService must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        AdminAuthFilter.applyNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (!AdminAuthFilter.isAuthenticatedAdmin(session)) {
            response.sendRedirect(request.getContextPath() + LOGIN_PATH);
            return;
        }

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));

        try {
            DashboardStats stats = analyticsService.getDashboardStats();
            request.setAttribute("dashboardStats", stats);
        } catch (SQLException ex) {
            System.err.println("[AdminDashboardServlet] Unable to load dashboard statistics: " + ex.getMessage());
            request.setAttribute("dashboardStats", new DashboardStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
            request.setAttribute("statsUnavailable", Boolean.TRUE);
        }

        request.getRequestDispatcher(DASHBOARD_VIEW).forward(request, response);
    }
}
