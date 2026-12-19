package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Exam;
import com.exam.service.ExamService;
import com.exam.service.ExamService.OperationResult;
import com.exam.service.ExamService.OperationStatus;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminExamServletsTest {

    @Test
    void listServletLoadsExamsForAuthenticatedAdmin() throws ServletException, IOException, SQLException {
        ExamService service = mock(ExamService.class);
        when(service.listExams("java", "DRAFT")).thenReturn(List.of(new Exam()));

        AdminExamListServlet servlet = new AdminExamListServlet(service);
        HttpServletRequest req = mockAdminReq();
        HttpServletResponse resp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getParameter("q")).thenReturn("java");
        when(req.getParameter("status")).thenReturn("DRAFT");
        when(req.getRequestDispatcher("/WEB-INF/views/admin/exams.jsp")).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(service).listExams("java", "DRAFT");
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void formServletCreateRedirectsOnSuccessAndForwardsOnValidationError() throws ServletException, IOException {
        ExamService service = mock(ExamService.class);
        when(service.createExam(eq("Java Exam"), eq("Desc"), eq("Java"), eq("Inst"),
                eq("45"), eq("2026-12-20T10:00"), eq("2026-12-20T12:00"), eq(""), eq("0"), anyList()))
                .thenReturn(new OperationResult(OperationStatus.CREATED, 8, null));
        when(service.createExam(eq(""), eq("Desc"), eq("Java"), eq("Inst"),
                eq("45"), eq("2026-12-20T10:00"), eq("2026-12-20T12:00"), eq(""), eq("0"), anyList()))
                .thenReturn(new OperationResult(OperationStatus.VALIDATION_ERROR, null, "Title required"));

        AdminExamFormServlet servlet = new AdminExamFormServlet(service);

        HttpServletRequest okReq = mockAdminReq();
        HttpServletResponse okResp = mock(HttpServletResponse.class);
        when(okReq.getServletPath()).thenReturn("/admin/exams/create");
        when(okReq.getParameter("title")).thenReturn("Java Exam");
        when(okReq.getParameter("description")).thenReturn("Desc");
        when(okReq.getParameter("category")).thenReturn("Java");
        when(okReq.getParameter("instructions")).thenReturn("Inst");
        when(okReq.getParameter("durationMinutes")).thenReturn("45");
        when(okReq.getParameter("startTime")).thenReturn("2026-12-20T10:00");
        when(okReq.getParameter("endTime")).thenReturn("2026-12-20T12:00");
        when(okReq.getParameter("marksPerQuestion")).thenReturn("");
        when(okReq.getParameter("negativeMarks")).thenReturn("0");
        when(okReq.getParameterValues("questionIds")).thenReturn(new String[]{"1", "2"});

        servlet.doPost(okReq, okResp);
        verify(okResp).sendRedirect("/OnlineExaminationSystem/admin/exams/view?id=8&created=1");

        HttpServletRequest badReq = mockAdminReq();
        HttpServletResponse badResp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(badReq.getServletPath()).thenReturn("/admin/exams/create");
        when(badReq.getParameter("title")).thenReturn("");
        when(badReq.getParameter("description")).thenReturn("Desc");
        when(badReq.getParameter("category")).thenReturn("Java");
        when(badReq.getParameter("instructions")).thenReturn("Inst");
        when(badReq.getParameter("durationMinutes")).thenReturn("45");
        when(badReq.getParameter("startTime")).thenReturn("2026-12-20T10:00");
        when(badReq.getParameter("endTime")).thenReturn("2026-12-20T12:00");
        when(badReq.getParameter("marksPerQuestion")).thenReturn("");
        when(badReq.getParameter("negativeMarks")).thenReturn("0");
        when(badReq.getRequestDispatcher("/WEB-INF/views/admin/exam-form.jsp")).thenReturn(dispatcher);

        servlet.doPost(badReq, badResp);
        verify(badReq).setAttribute("errorMessage", "Title required");
        verify(dispatcher).forward(badReq, badResp);
    }

    @Test
    void examActionAndQuestionsServletsEnforcePostOnlyAndPrgRedirects() throws IOException {
        ExamService service = mock(ExamService.class);
        when(service.publishExam(8)).thenReturn(new OperationResult(OperationStatus.PUBLISHED, 8, null));
        when(service.assignQuestions(8, List.of(10, 11)))
                .thenReturn(new OperationResult(OperationStatus.QUESTIONS_UPDATED, 8, null));

        AdminExamActionServlet actionServlet = new AdminExamActionServlet(service);
        HttpServletRequest getActionReq = mockAdminReq();
        HttpServletResponse getActionResp = mock(HttpServletResponse.class);
        actionServlet.doGet(getActionReq, getActionResp);
        verify(service, never()).publishExam(8);
        verify(getActionResp).sendRedirect("/OnlineExaminationSystem/admin/exams");

        HttpServletRequest pubReq = mockAdminReq();
        HttpServletResponse pubResp = mock(HttpServletResponse.class);
        when(pubReq.getServletPath()).thenReturn("/admin/exams/publish");
        when(pubReq.getParameter("id")).thenReturn("8");
        when(pubReq.getParameter("from")).thenReturn("detail");
        actionServlet.doPost(pubReq, pubResp);
        verify(pubResp).sendRedirect("/OnlineExaminationSystem/admin/exams/view?id=8&published=1");

        AdminExamQuestionsServlet qServlet = new AdminExamQuestionsServlet(service);
        HttpServletRequest addQReq = mockAdminReq();
        HttpServletResponse addQResp = mock(HttpServletResponse.class);
        when(addQReq.getServletPath()).thenReturn("/admin/exams/questions/add");
        when(addQReq.getParameter("examId")).thenReturn("8");
        when(addQReq.getParameterValues("questionIds")).thenReturn(new String[]{"10", "11"});
        qServlet.doPost(addQReq, addQResp);
        verify(addQResp).sendRedirect("/OnlineExaminationSystem/admin/exams/view?id=8&q_added=1");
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
