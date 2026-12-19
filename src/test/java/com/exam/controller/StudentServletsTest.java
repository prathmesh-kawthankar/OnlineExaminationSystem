package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.model.Student;
import com.exam.service.StudentService;
import com.exam.service.StudentService.AuthResult;
import com.exam.service.StudentService.AuthStatus;
import com.exam.service.StudentService.RegistrationResult;
import com.exam.service.StudentService.RegistrationStatus;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentServletsTest {

    @Test
    void registerPostRedirectsWithPrgOnSuccessAndPreservesNonSensitiveFieldsOnError()
            throws ServletException, IOException {
        StudentService service = mock(StudentService.class);
        Student created = new Student(15, "Test Student", "student@example.com", "student01", null, null);

        when(service.register("Test Student", "student@example.com", "student01", "SamplePass#2026", "SamplePass#2026"))
                .thenReturn(new RegistrationResult(RegistrationStatus.SUCCESS, created, null));
        when(service.register("Test Student", "student@example.com", "student01", "SamplePass#2026", "Mismatch"))
                .thenReturn(new RegistrationResult(RegistrationStatus.VALIDATION_ERROR, null, "Password and confirm password do not match."));

        StudentRegisterServlet servlet = new StudentRegisterServlet(service);

        // Success case -> PRG redirect
        HttpServletRequest okReq = mock(HttpServletRequest.class);
        HttpServletResponse okResp = mock(HttpServletResponse.class);
        when(okReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(okReq.getParameter("fullName")).thenReturn("Test Student");
        when(okReq.getParameter("email")).thenReturn("student@example.com");
        when(okReq.getParameter("username")).thenReturn("student01");
        when(okReq.getParameter("password")).thenReturn("SamplePass#2026");
        when(okReq.getParameter("confirmPassword")).thenReturn("SamplePass#2026");

        servlet.doPost(okReq, okResp);
        verify(okResp).sendRedirect("/OnlineExaminationSystem/student/login?registered=1");

        // Error case -> forward back without passwords
        HttpServletRequest badReq = mock(HttpServletRequest.class);
        HttpServletResponse badResp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(badReq.getParameter("fullName")).thenReturn("Test Student");
        when(badReq.getParameter("email")).thenReturn("student@example.com");
        when(badReq.getParameter("username")).thenReturn("student01");
        when(badReq.getParameter("password")).thenReturn("SamplePass#2026");
        when(badReq.getParameter("confirmPassword")).thenReturn("Mismatch");
        when(badReq.getRequestDispatcher("/WEB-INF/views/student/register.jsp")).thenReturn(dispatcher);

        servlet.doPost(badReq, badResp);
        verify(badReq).setAttribute("errorMessage", "Password and confirm password do not match.");
        verify(badReq).setAttribute("enteredFullName", "Test Student");
        verify(badReq).setAttribute("enteredEmail", "student@example.com");
        verify(badReq).setAttribute("enteredUsername", "student01");
        verify(badReq, never()).setAttribute(anyString(), eq("SamplePass#2026"));
        verify(dispatcher).forward(badReq, badResp);
    }

    @Test
    void loginPostRejectsInvalidAndPreventsSessionFixationOnSuccess() throws ServletException, IOException {
        StudentService service = mock(StudentService.class);
        Student student = new Student(
                15, "Test Student", "student@example.com", "student01", "$2a$12$hash", Timestamp.from(Instant.now()));

        when(service.authenticate("student01", "wrong"))
                .thenReturn(new AuthResult(AuthStatus.INVALID_CREDENTIALS, null, "Invalid username/email or password."));
        when(service.authenticate("student01", "SamplePass#2026"))
                .thenReturn(new AuthResult(AuthStatus.SUCCESS, student, null));

        StudentLoginServlet servlet = new StudentLoginServlet(service);

        // Failure case -> no session created
        HttpServletRequest badReq = mock(HttpServletRequest.class);
        HttpServletResponse badResp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(badReq.getParameter("identifier")).thenReturn("student01");
        when(badReq.getParameter("password")).thenReturn("wrong");
        when(badReq.getRequestDispatcher("/WEB-INF/views/student/login.jsp")).thenReturn(dispatcher);

        servlet.doPost(badReq, badResp);
        verify(badReq, never()).getSession(true);
        verify(badReq).setAttribute("errorMessage", "Invalid username/email or password.");
        verify(dispatcher).forward(badReq, badResp);

        // Success case with pre-existing non-admin session -> invalidated and recreated
        HttpServletRequest okReq = mock(HttpServletRequest.class);
        HttpServletResponse okResp = mock(HttpServletResponse.class);
        HttpSession oldSession = mock(HttpSession.class);
        HttpSession newSession = mock(HttpSession.class);

        when(okReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(okReq.getParameter("identifier")).thenReturn("student01");
        when(okReq.getParameter("password")).thenReturn("SamplePass#2026");
        when(okReq.getSession(false)).thenReturn(oldSession);
        when(okReq.getSession(true)).thenReturn(newSession);

        servlet.doPost(okReq, okResp);

        verify(oldSession).invalidate();
        verify(newSession).setMaxInactiveInterval(1800);
        verify(newSession).setAttribute(StudentAuthFilter.SESSION_STUDENT_ID, 15);
        verify(newSession).setAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME, "student01");
        verify(newSession).setAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME, "Test Student");
        verify(newSession, never()).setAttribute(anyString(), eq("$2a$12$hash"));
        verify(okResp).sendRedirect("/OnlineExaminationSystem/student/dashboard");
    }

    @Test
    void loginPostPreservesActiveAdminSessionWhileChangingSessionId() throws ServletException, IOException {
        StudentService service = mock(StudentService.class);
        Student student = new Student(
                15, "Test Student", "student@example.com", "student01", "$2a$12$hash", Timestamp.from(Instant.now()));
        when(service.authenticate("student01", "SamplePass#2026"))
                .thenReturn(new AuthResult(AuthStatus.SUCCESS, student, null));

        StudentLoginServlet servlet = new StudentLoginServlet(service);
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession activeAdminSession = mock(HttpSession.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getParameter("identifier")).thenReturn("student01");
        when(req.getParameter("password")).thenReturn("SamplePass#2026");
        when(req.getSession(false)).thenReturn(activeAdminSession);
        when(activeAdminSession.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID)).thenReturn(1);
        when(activeAdminSession.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME)).thenReturn("admin");

        servlet.doPost(req, resp);

        verify(activeAdminSession, never()).invalidate();
        verify(req).changeSessionId();
        verify(activeAdminSession).setAttribute(StudentAuthFilter.SESSION_STUDENT_ID, 15);
        verify(resp).sendRedirect("/OnlineExaminationSystem/student/dashboard");
    }

    @Test
    void dashboardAndLogoutBehaveSecurely() throws ServletException, IOException {
        StudentDashboardServlet dashboardServlet = new StudentDashboardServlet();

        HttpServletRequest authReq = mock(HttpServletRequest.class);
        HttpServletResponse authResp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(authReq.getSession(false)).thenReturn(session);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(15);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student01");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Test Student");
        when(authReq.getRequestDispatcher("/WEB-INF/views/student/dashboard.jsp")).thenReturn(dispatcher);

        dashboardServlet.doGet(authReq, authResp);
        verify(authReq).setAttribute("studentFullName", "Test Student");
        verify(authReq).setAttribute("studentUsername", "student01");
        verify(dispatcher).forward(authReq, authResp);

        StudentLogoutServlet logoutServlet = new StudentLogoutServlet();

        // GET /student/logout does not invalidate session
        HttpServletRequest getLogoutReq = mock(HttpServletRequest.class);
        HttpServletResponse getLogoutResp = mock(HttpServletResponse.class);
        when(getLogoutReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(getLogoutReq.getSession(false)).thenReturn(session);

        logoutServlet.doGet(getLogoutReq, getLogoutResp);
        verify(session, never()).invalidate();
        verify(getLogoutResp).sendRedirect("/OnlineExaminationSystem/student/dashboard");

        // POST /student/logout invalidates session and redirects
        HttpServletRequest postLogoutReq = mock(HttpServletRequest.class);
        HttpServletResponse postLogoutResp = mock(HttpServletResponse.class);
        when(postLogoutReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(postLogoutReq.getSession(false)).thenReturn(session);

        logoutServlet.doPost(postLogoutReq, postLogoutResp);
        verify(session).invalidate();
        verify(postLogoutResp).sendRedirect("/OnlineExaminationSystem/student/login?logout=1");
    }

    @Test
    void registerGetRendersFormEvenWhenStudentAlreadyLoggedInAndLogoutPreservesAdmin()
            throws ServletException, IOException {
        StudentService service = mock(StudentService.class);
        StudentRegisterServlet registerServlet = new StudentRegisterServlet(service);

        HttpServletRequest regReq = mock(HttpServletRequest.class);
        HttpServletResponse regResp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(regReq.getSession(false)).thenReturn(session);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(15);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student01");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Test Student");
        when(regReq.getRequestDispatcher("/WEB-INF/views/student/register.jsp")).thenReturn(dispatcher);

        registerServlet.doGet(regReq, regResp);

        verify(regResp, never()).sendRedirect(anyString());
        verify(regReq).setAttribute("alreadySignedInStudent", "student01");
        verify(dispatcher).forward(regReq, regResp);

        StudentLogoutServlet logoutServlet = new StudentLogoutServlet();
        HttpServletRequest logoutReq = mock(HttpServletRequest.class);
        HttpServletResponse logoutResp = mock(HttpServletResponse.class);
        when(logoutReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(logoutReq.getSession(false)).thenReturn(session);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID)).thenReturn(1);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME)).thenReturn("admin");

        logoutServlet.doPost(logoutReq, logoutResp);

        verify(session, never()).invalidate();
        verify(logoutReq).changeSessionId();
        verify(session).removeAttribute(StudentAuthFilter.SESSION_STUDENT_ID);
        verify(session).removeAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME);
        verify(session).removeAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME);
        verify(logoutResp).sendRedirect("/OnlineExaminationSystem/student/login?logout=1");
    }
}
