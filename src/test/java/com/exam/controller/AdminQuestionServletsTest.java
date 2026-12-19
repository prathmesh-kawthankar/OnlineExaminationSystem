package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.model.Question;
import com.exam.service.QuestionService;
import com.exam.service.QuestionService.OperationResult;
import com.exam.service.QuestionService.OperationStatus;
import com.exam.service.QuestionService.QuestionPage;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminQuestionServletsTest {

    @Test
    void listServletPassesSearchAndPaginationToView() throws ServletException, IOException, SQLException {
        QuestionService service = mock(QuestionService.class);
        QuestionPage mockPage = new QuestionPage(List.of(new Question()), 1, 1, 1, 1, 10, List.of("Java"));
        when(service.getQuestionsPage("java", "Java", "EASY", false, 2, 10)).thenReturn(mockPage);

        AdminQuestionListServlet servlet = new AdminQuestionListServlet(service);
        HttpServletRequest req = mockAdminReq();
        HttpServletResponse resp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getParameter("q")).thenReturn("java");
        when(req.getParameter("category")).thenReturn("Java");
        when(req.getParameter("difficulty")).thenReturn("EASY");
        when(req.getParameter("page")).thenReturn("2");
        when(req.getRequestDispatcher("/WEB-INF/views/admin/questions.jsp")).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(req).setAttribute("questionPage", mockPage);
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void formServletAddPostRedirectsOnSuccessAndForwardsOnValidationError() throws ServletException, IOException {
        QuestionService service = mock(QuestionService.class);
        when(service.createQuestion("What is HTTP?", "A", "B", "C", "D", "A", "1", "Web", "EASY"))
                .thenReturn(new OperationResult(OperationStatus.CREATED, 10, null));
        when(service.createQuestion("", "A", "B", "C", "D", "A", "1", "Web", "EASY"))
                .thenReturn(new OperationResult(OperationStatus.VALIDATION_ERROR, null, "Question text required"));

        AdminQuestionFormServlet servlet = new AdminQuestionFormServlet(service);

        HttpServletRequest okReq = mockAdminReq();
        HttpServletResponse okResp = mock(HttpServletResponse.class);
        when(okReq.getServletPath()).thenReturn("/admin/questions/add");
        when(okReq.getParameter("questionText")).thenReturn("What is HTTP?");
        when(okReq.getParameter("optionA")).thenReturn("A");
        when(okReq.getParameter("optionB")).thenReturn("B");
        when(okReq.getParameter("optionC")).thenReturn("C");
        when(okReq.getParameter("optionD")).thenReturn("D");
        when(okReq.getParameter("correctOption")).thenReturn("A");
        when(okReq.getParameter("marks")).thenReturn("1");
        when(okReq.getParameter("category")).thenReturn("Web");
        when(okReq.getParameter("difficulty")).thenReturn("EASY");

        servlet.doPost(okReq, okResp);
        verify(okResp).sendRedirect("/OnlineExaminationSystem/admin/questions?created=1");

        HttpServletRequest badReq = mockAdminReq();
        HttpServletResponse badResp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(badReq.getServletPath()).thenReturn("/admin/questions/add");
        when(badReq.getParameter("questionText")).thenReturn("");
        when(badReq.getParameter("optionA")).thenReturn("A");
        when(badReq.getParameter("optionB")).thenReturn("B");
        when(badReq.getParameter("optionC")).thenReturn("C");
        when(badReq.getParameter("optionD")).thenReturn("D");
        when(badReq.getParameter("correctOption")).thenReturn("A");
        when(badReq.getParameter("marks")).thenReturn("1");
        when(badReq.getParameter("category")).thenReturn("Web");
        when(badReq.getParameter("difficulty")).thenReturn("EASY");
        when(badReq.getRequestDispatcher("/WEB-INF/views/admin/question-form.jsp")).thenReturn(dispatcher);

        servlet.doPost(badReq, badResp);
        verify(badReq).setAttribute("errorMessage", "Question text required");
        verify(dispatcher).forward(badReq, badResp);
    }

    @Test
    void actionServletHandlesDeleteInUseArchiveAndBlocksGetMutation() throws IOException {
        QuestionService service = mock(QuestionService.class);
        when(service.deleteQuestion(7))
                .thenReturn(new OperationResult(OperationStatus.IN_USE, 7, "In use"));
        when(service.archiveQuestion(7))
                .thenReturn(new OperationResult(OperationStatus.ARCHIVED, 7, null));

        AdminQuestionActionServlet servlet = new AdminQuestionActionServlet(service);

        HttpServletRequest getReq = mockAdminReq();
        HttpServletResponse getResp = mock(HttpServletResponse.class);
        servlet.doGet(getReq, getResp);
        verify(service, never()).deleteQuestion(anyInt());
        verify(getResp).sendRedirect("/OnlineExaminationSystem/admin/questions");

        HttpServletRequest delReq = mockAdminReq();
        HttpServletResponse delResp = mock(HttpServletResponse.class);
        when(delReq.getServletPath()).thenReturn("/admin/questions/delete");
        when(delReq.getParameter("id")).thenReturn("7");
        servlet.doPost(delReq, delResp);
        verify(delResp).sendRedirect("/OnlineExaminationSystem/admin/questions?error=in_use");

        HttpServletRequest archReq = mockAdminReq();
        HttpServletResponse archResp = mock(HttpServletResponse.class);
        when(archReq.getServletPath()).thenReturn("/admin/questions/archive");
        when(archReq.getParameter("id")).thenReturn("7");
        servlet.doPost(archReq, archResp);
        verify(archResp).sendRedirect("/OnlineExaminationSystem/admin/questions?archived=1");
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
