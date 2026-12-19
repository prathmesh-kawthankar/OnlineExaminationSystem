package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.service.AdminAnalyticsService;
import com.exam.service.AdminAnalyticsService.StudentProfileData;
import com.exam.service.AdminAnalyticsService.StudentsPage;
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
 * Displays registered students and individual student examination histories for admins.
 */
@WebServlet(name = "AdminStudentsServlet", urlPatterns = {"/admin/students", "/admin/students/view"})
public class AdminStudentsServlet extends HttpServlet {

    private static final String STUDENTS_VIEW = "/WEB-INF/views/admin/students.jsp";
    private static final String STUDENT_DETAIL_VIEW = "/WEB-INF/views/admin/student-detail.jsp";
    private static final String STUDENTS_PATH = "/admin/students";
    private static final String LOGIN_PATH = "/admin/login";

    private final AdminAnalyticsService analyticsService;

    public AdminStudentsServlet() {
        this(new AdminAnalyticsService());
    }

    public AdminStudentsServlet(AdminAnalyticsService analyticsService) {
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

        if (isDetailRequest(request)) {
            int studentId = parsePositiveInt(request.getParameter("id"));
            if (studentId <= 0) {
                response.sendRedirect(request.getContextPath() + STUDENTS_PATH + "?error=not_found");
                return;
            }
            try {
                Optional<StudentProfileData> profileOpt = analyticsService.getStudentProfile(studentId);
                if (profileOpt.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + STUDENTS_PATH + "?error=not_found");
                    return;
                }
                request.setAttribute("studentProfile", profileOpt.get());
                request.getRequestDispatcher(STUDENT_DETAIL_VIEW).forward(request, response);
            } catch (SQLException ex) {
                System.err.println("[AdminStudentsServlet] Database error loading student profile: " + ex.getMessage());
                response.sendRedirect(request.getContextPath() + STUDENTS_PATH + "?error=db_error");
            }
            return;
        }

        String searchQuery = request.getParameter("q") == null ? "" : request.getParameter("q").trim();
        int page = Math.max(1, parsePositiveInt(request.getParameter("page")));
        request.setAttribute("searchQuery", searchQuery);

        String errorCode = request.getParameter("error");
        if ("not_found".equals(errorCode)) {
            request.setAttribute("errorMessage", "The requested student record was not found.");
        } else if ("db_error".equals(errorCode)) {
            request.setAttribute("errorMessage", "Unable to load student records due to a database error.");
        }

        try {
            StudentsPage studentsPage = analyticsService.getStudentsPage(searchQuery, page);
            request.setAttribute("studentsPage", studentsPage);
        } catch (SQLException ex) {
            System.err.println("[AdminStudentsServlet] Database error listing students: " + ex.getMessage());
            request.setAttribute("errorMessage", "Unable to load students due to a database error.");
        }

        request.getRequestDispatcher(STUDENTS_VIEW).forward(request, response);
    }

    private static boolean isDetailRequest(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        if (servletPath != null && servletPath.endsWith("/view")) {
            return true;
        }
        String uri = request.getRequestURI();
        return uri != null && uri.endsWith("/view");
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
