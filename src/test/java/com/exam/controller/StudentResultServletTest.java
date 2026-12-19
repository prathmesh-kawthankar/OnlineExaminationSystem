package com.exam.controller;

import com.exam.filter.StudentAuthFilter;
import com.exam.model.ExamAttempt;
import com.exam.model.StudentAnswer;
import com.exam.service.StudentExamService;
import com.exam.service.StudentExamService.StudentResultDetail;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentResultServletTest {

    @Test
    void resultServletRendersHistoryAndProtectsUnownedOrUnsubmittedResults()
            throws ServletException, IOException, SQLException {
        StudentExamService service = mock(StudentExamService.class);
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(77);
        attempt.setStatus(ExamAttempt.STATUS_SUBMITTED);
        attempt.setEvaluationStatus(ExamAttempt.EVAL_EVALUATED);

        when(service.getStudentResultHistory(5)).thenReturn(List.of(attempt));
        when(service.getStudentResultDetail(77, 5))
                .thenReturn(Optional.of(new StudentResultDetail(attempt, List.of(new StudentAnswer()))));
        when(service.getStudentResultDetail(99, 5)).thenReturn(Optional.empty());

        StudentResultServlet servlet = new StudentResultServlet(service);

        // History list
        HttpServletRequest listReq = mockStudentReq("/student/results");
        HttpServletResponse listResp = mock(HttpServletResponse.class);
        RequestDispatcher listDispatcher = mock(RequestDispatcher.class);
        when(listReq.getRequestDispatcher("/WEB-INF/views/student/results.jsp")).thenReturn(listDispatcher);
        servlet.doGet(listReq, listResp);
        verify(listDispatcher).forward(listReq, listResp);

        // Detail view (owned & finalized)
        HttpServletRequest detailReq = mockStudentReq("/student/results/view");
        HttpServletResponse detailResp = mock(HttpServletResponse.class);
        RequestDispatcher detailDispatcher = mock(RequestDispatcher.class);
        when(detailReq.getParameter("attemptId")).thenReturn("77");
        when(detailReq.getRequestDispatcher("/WEB-INF/views/student/result-detail.jsp")).thenReturn(detailDispatcher);
        servlet.doGet(detailReq, detailResp);
        verify(detailDispatcher).forward(detailReq, detailResp);

        // Blocked unowned/in-progress attempt
        HttpServletRequest blockedReq = mockStudentReq("/student/results/view");
        HttpServletResponse blockedResp = mock(HttpServletResponse.class);
        when(blockedReq.getParameter("attemptId")).thenReturn("99");
        servlet.doGet(blockedReq, blockedResp);
        verify(blockedResp).sendRedirect("/OnlineExaminationSystem/student/results?error=not_found");
    }

    private static HttpServletRequest mockStudentReq(String servletPath) {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getServletPath()).thenReturn(servletPath);
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(5);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student01");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Test Student");
        return req;
    }
}
