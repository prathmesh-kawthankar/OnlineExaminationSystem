package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Exam;
import com.exam.service.AdminAnalyticsService;
import com.exam.service.AdminAnalyticsService.ResultsPage;
import com.exam.service.AdminAnalyticsService.StudentsPage;
import com.exam.service.ExamService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminAnalyticsServletsTest {

    @Test
    void resultsExportStreamsCsvForAuthorizedAdmin() throws IOException, SQLException {
        AdminAnalyticsService analyticsService = mock(AdminAnalyticsService.class);
        ExamService examService = mock(ExamService.class);

        when(examService.getExamById(3)).thenReturn(Optional.of(new Exam()));
        when(analyticsService.buildExamResultsCsv(3)).thenReturn("Attempt ID,Student Name\n1,Alice\n");

        AdminResultExportServlet servlet = new AdminResultExportServlet(analyticsService, examService);
        HttpServletRequest req = mockAdminReq();
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));
        when(req.getParameter("examId")).thenReturn("3");

        servlet.doGet(req, resp);

        verify(resp).setContentType("text/csv; charset=UTF-8");
        verify(resp).setHeader("Content-Disposition", "attachment; filename=\"exam-3-results.csv\"");
        assertTrue(sw.toString().contains("Alice"));
    }

    @Test
    void resultsAndStudentsServletsLoadPagesForAdmin() throws ServletException, IOException, SQLException {
        AdminAnalyticsService analyticsService = mock(AdminAnalyticsService.class);
        ExamService examService = mock(ExamService.class);

        when(examService.listExams("", "")).thenReturn(List.of());
        when(analyticsService.getResultsPage(null, "", "", "submitted_desc", 1))
                .thenReturn(new ResultsPage(List.of(), 0, 1, 1, null));
        when(analyticsService.getStudentsPage("", 1))
                .thenReturn(new StudentsPage(List.of(), 0, 1, 1));

        AdminResultsServlet resultsServlet = new AdminResultsServlet(analyticsService, examService);
        HttpServletRequest rReq = mockAdminReq();
        HttpServletResponse rResp = mock(HttpServletResponse.class);
        RequestDispatcher rDisp = mock(RequestDispatcher.class);
        when(rReq.getServletPath()).thenReturn("/admin/results");
        when(rReq.getRequestDispatcher("/WEB-INF/views/admin/results.jsp")).thenReturn(rDisp);
        resultsServlet.doGet(rReq, rResp);
        verify(rDisp).forward(rReq, rResp);

        AdminStudentsServlet studentsServlet = new AdminStudentsServlet(analyticsService);
        HttpServletRequest sReq = mockAdminReq();
        HttpServletResponse sResp = mock(HttpServletResponse.class);
        RequestDispatcher sDisp = mock(RequestDispatcher.class);
        when(sReq.getServletPath()).thenReturn("/admin/students");
        when(sReq.getRequestDispatcher("/WEB-INF/views/admin/students.jsp")).thenReturn(sDisp);
        studentsServlet.doGet(sReq, sResp);
        verify(sDisp).forward(sReq, sResp);
    }

    private static HttpServletRequest mockAdminReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID)).thenReturn(1);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME)).thenReturn("admin");
        return req;
    }
}
