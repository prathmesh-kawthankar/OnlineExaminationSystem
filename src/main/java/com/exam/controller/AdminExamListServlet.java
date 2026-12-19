package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Exam;
import com.exam.service.ExamService;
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
 * Displays the protected administrator examination management list.
 */
@WebServlet(name = "AdminExamListServlet", urlPatterns = {"/admin/exams"})
public class AdminExamListServlet extends HttpServlet {

    private static final String EXAMS_VIEW = "/WEB-INF/views/admin/exams.jsp";
    private static final String LOGIN_PATH = "/admin/login";

    private final ExamService examService;

    public AdminExamListServlet() {
        this(new ExamService());
    }

    public AdminExamListServlet(ExamService examService) {
        this.examService = Objects.requireNonNull(examService, "examService must not be null");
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

        String searchQuery = request.getParameter("q") == null ? "" : request.getParameter("q").trim();
        String statusFilter = request.getParameter("status") == null ? "" : request.getParameter("status").trim();

        request.setAttribute("adminUsername", session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME));
        request.setAttribute("searchQuery", searchQuery);
        request.setAttribute("selectedStatus", statusFilter);

        applyStatusFlash(request);

        try {
            List<Exam> exams = examService.listExams(searchQuery, statusFilter);
            request.setAttribute("exams", exams);
        } catch (SQLException ex) {
            System.err.println("[AdminExamListServlet] Database error listing exams: " + ex.getMessage());
            request.setAttribute("errorMessage", "Unable to load examinations due to a database error.");
            request.setAttribute("exams", List.of());
        }

        request.getRequestDispatcher(EXAMS_VIEW).forward(request, response);
    }

    private static void applyStatusFlash(HttpServletRequest request) {
        if ("1".equals(request.getParameter("published"))) {
            request.setAttribute("successMessage", "Exam published successfully and scheduled for students.");
        } else if ("1".equals(request.getParameter("unpublished"))) {
            request.setAttribute("successMessage", "Exam reverted to DRAFT status.");
        } else if ("1".equals(request.getParameter("closed"))) {
            request.setAttribute("successMessage", "Exam closed. No new attempts can be started.");
        } else if ("1".equals(request.getParameter("deleted"))) {
            request.setAttribute("successMessage", "Draft exam deleted.");
        }

        String errorCode = request.getParameter("error");
        if ("not_found".equals(errorCode)) {
            request.setAttribute("errorMessage", "The requested examination could not be found.");
        } else if ("no_questions".equals(errorCode)) {
            request.setAttribute("errorMessage",
                    "Cannot publish an exam without assigned questions. Add at least one question first.");
        } else if ("invalid_state".equals(errorCode)) {
            request.setAttribute("errorMessage",
                    "This action is not allowed in the exam's current status or because student attempts exist.");
        } else if ("db_error".equals(errorCode)) {
            request.setAttribute("errorMessage", "Operation failed due to a database error.");
        }
    }
}
