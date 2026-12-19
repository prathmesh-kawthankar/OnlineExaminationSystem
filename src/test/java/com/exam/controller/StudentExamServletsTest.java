package com.exam.controller;

import com.exam.dao.StudentExamDAO.FinalizeOutcome;
import com.exam.dao.StudentExamDAO.FinalizeStatus;
import com.exam.dao.StudentExamDAO.SaveAnswerStatus;
import com.exam.dao.StudentExamDAO.StartAttemptOutcome;
import com.exam.dao.StudentExamDAO.StartOutcomeStatus;
import com.exam.filter.StudentAuthFilter;
import com.exam.model.ExamAttempt;
import com.exam.model.Question;
import com.exam.service.StudentExamService;
import com.exam.service.StudentExamService.ExamSessionData;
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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentExamServletsTest {

    @Test
    void startServletRedirectsToTakeWhenStartedAndSubmittedWhenAlreadySubmitted() throws IOException, SQLException {
        StudentExamService service = mock(StudentExamService.class);
        ExamAttempt startedAttempt = new ExamAttempt();
        startedAttempt.setId(77);

        when(service.startOrResumeExam(5, 10, true))
                .thenReturn(new StartAttemptOutcome(StartOutcomeStatus.STARTED, startedAttempt, null))
                .thenReturn(new StartAttemptOutcome(StartOutcomeStatus.ALREADY_SUBMITTED, startedAttempt, "Done"));

        StudentExamStartServlet servlet = new StudentExamStartServlet(service);

        HttpServletRequest req1 = mockStudentReq();
        HttpServletResponse resp1 = mock(HttpServletResponse.class);
        when(req1.getParameter("examId")).thenReturn("10");
        when(req1.getParameter("confirmed")).thenReturn("1");
        servlet.doPost(req1, resp1);
        verify(resp1).sendRedirect("/OnlineExaminationSystem/student/exam/take?attemptId=77&q=1");

        HttpServletRequest req2 = mockStudentReq();
        HttpServletResponse resp2 = mock(HttpServletResponse.class);
        when(req2.getParameter("examId")).thenReturn("10");
        when(req2.getParameter("confirmed")).thenReturn("1");
        servlet.doPost(req2, resp2);
        verify(resp2).sendRedirect("/OnlineExaminationSystem/student/exam/submitted?attemptId=77");
    }

    @Test
    void takeServletRendersActiveQuestionAndSavesAnswerOnNavigation()
            throws ServletException, IOException, SQLException {
        StudentExamService service = mock(StudentExamService.class);
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(77);
        attempt.setExamTitle("Java Quiz");
        attempt.setStatus(ExamAttempt.STATUS_IN_PROGRESS);

        Question q1 = new Question();
        q1.setId(1);
        q1.setQuestionText("Q1?");
        Question q2 = new Question();
        q2.setId(2);
        q2.setQuestionText("Q2?");

        when(service.loadExamSession(77, 5))
                .thenReturn(Optional.of(new ExamSessionData(attempt, List.of(q1, q2), Map.of(), 900L)));
        when(service.saveAnswer(77, 5, 1, "B")).thenReturn(SaveAnswerStatus.SAVED);

        StudentExamTakeServlet servlet = new StudentExamTakeServlet(service);

        HttpServletRequest getReq = mockStudentReq();
        HttpServletResponse getResp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(getReq.getParameter("attemptId")).thenReturn("77");
        when(getReq.getParameter("q")).thenReturn("1");
        when(getReq.getRequestDispatcher("/WEB-INF/views/student/exam-take.jsp")).thenReturn(dispatcher);
        servlet.doGet(getReq, getResp);
        verify(dispatcher).forward(getReq, getResp);

        HttpServletRequest postReq = mockStudentReq();
        HttpServletResponse postResp = mock(HttpServletResponse.class);
        when(postReq.getParameter("attemptId")).thenReturn("77");
        when(postReq.getParameter("questionId")).thenReturn("1");
        when(postReq.getParameter("currentIndex")).thenReturn("1");
        when(postReq.getParameter("selectedOption")).thenReturn("B");
        when(postReq.getParameter("nav")).thenReturn("next");
        servlet.doPost(postReq, postResp);
        verify(service).saveAnswer(77, 5, 1, "B");
        verify(postResp).sendRedirect("/OnlineExaminationSystem/student/exam/take?attemptId=77&q=2");

        HttpServletRequest multiNavReq = mockStudentReq();
        HttpServletResponse multiNavResp = mock(HttpServletResponse.class);
        when(multiNavReq.getParameter("attemptId")).thenReturn("77");
        when(multiNavReq.getParameter("questionId")).thenReturn("2");
        when(multiNavReq.getParameter("currentIndex")).thenReturn("2");
        when(multiNavReq.getParameter("selectedOption")).thenReturn("A");
        when(multiNavReq.getParameterValues("nav")).thenReturn(new String[]{"save", "review"});
        when(service.saveAnswer(77, 5, 2, "A")).thenReturn(SaveAnswerStatus.SAVED);
        servlet.doPost(multiNavReq, multiNavResp);
        verify(multiNavResp).sendRedirect("/OnlineExaminationSystem/student/exam/confirm?attemptId=77");
    }

    @Test
    void saveAnswerAjaxAndSubmitServletEnforceOwnershipAndPrg() throws IOException, SQLException {
        StudentExamService service = mock(StudentExamService.class);
        when(service.saveAnswer(77, 5, 1, "A")).thenReturn(SaveAnswerStatus.SAVED);
        ExamAttempt submitted = new ExamAttempt();
        submitted.setId(77);
        submitted.setStatus(ExamAttempt.STATUS_SUBMITTED);
        when(service.submitAttempt(77, 5, null, null))
                .thenReturn(new FinalizeOutcome(FinalizeStatus.FINALIZED, submitted));

        StudentExamSaveAnswerServlet ajaxServlet = new StudentExamSaveAnswerServlet(service);
        HttpServletRequest ajaxReq = mockStudentReq();
        HttpServletResponse ajaxResp = mock(HttpServletResponse.class);
        StringWriter sw = new StringWriter();
        when(ajaxResp.getWriter()).thenReturn(new PrintWriter(sw));
        when(ajaxReq.getParameter("attemptId")).thenReturn("77");
        when(ajaxReq.getParameter("questionId")).thenReturn("1");
        when(ajaxReq.getParameter("selectedOption")).thenReturn("A");

        ajaxServlet.doPost(ajaxReq, ajaxResp);
        verify(ajaxResp).setStatus(HttpServletResponse.SC_OK);
        assertTrue(sw.toString().contains("SAVED"));

        StudentExamSubmitServlet submitServlet = new StudentExamSubmitServlet(service);
        HttpServletRequest subReq = mockStudentReq();
        HttpServletResponse subResp = mock(HttpServletResponse.class);
        when(subReq.getParameter("attemptId")).thenReturn("77");
        submitServlet.doPost(subReq, subResp);
        verify(subResp).sendRedirect("/OnlineExaminationSystem/student/exam/submitted?attemptId=77");
    }

    private static HttpServletRequest mockStudentReq() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(5);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student01");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Test Student");
        return req;
    }
}
