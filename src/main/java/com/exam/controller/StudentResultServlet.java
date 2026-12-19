package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.model.ExamAttempt;
import com.exam.service.StudentExamService;
import com.exam.service.StudentExamService.StudentResultDetail;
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
import java.util.Optional;

/**
 * Displays authenticated student result history and per-attempt answer review.
 */
@WebServlet(name = "StudentResultServlet", urlPatterns = {"/student/results", "/student/results/view"})
public class StudentResultServlet extends HttpServlet {

    private static final String RESULTS_VIEW = "/WEB-INF/views/student/results.jsp";
    private static final String RESULT_DETAIL_VIEW = "/WEB-INF/views/student/result-detail.jsp";
    private static final String RESULTS_PATH = "/student/results";
    private static final String LOGIN_PATH = "/student/login";

    private final StudentExamService studentExamService;

    public StudentResultServlet() {
        this(new StudentExamService());
    }

    public StudentResultServlet(StudentExamService studentExamService) {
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

        if (isDetailRequest(request)) {
            int attemptId = parsePositiveInt(request.getParameter("attemptId"));
            if (attemptId <= 0) {
                response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=not_found");
                return;
            }
            try {
                Optional<StudentResultDetail> detailOpt = studentExamService.getStudentResultDetail(attemptId, studentId);
                if (detailOpt.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=not_found");
                    return;
                }
                request.setAttribute("resultDetail", detailOpt.get());
                request.getRequestDispatcher(RESULT_DETAIL_VIEW).forward(request, response);
            } catch (SQLException ex) {
                System.err.println("[StudentResultServlet] Database error loading result detail: " + ex.getMessage());
                response.sendRedirect(request.getContextPath() + RESULTS_PATH + "?error=db_error");
            }
            return;
        }

        String errorCode = request.getParameter("error");
        if ("not_found".equals(errorCode)) {
            request.setAttribute("errorMessage", "The requested result is unavailable or not yet finalized.");
        } else if ("db_error".equals(errorCode)) {
            request.setAttribute("errorMessage", "Unable to load result details due to a database error.");
        }

        try {
            List<ExamAttempt> history = studentExamService.getStudentResultHistory(studentId);
            request.setAttribute("resultHistory", history);
        } catch (SQLException ex) {
            System.err.println("[StudentResultServlet] Database error loading history: " + ex.getMessage());
            request.setAttribute("errorMessage", "Unable to load result history due to a database error.");
            request.setAttribute("resultHistory", List.of());
        }

        request.getRequestDispatcher(RESULTS_VIEW).forward(request, response);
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
