package com.exam.controller;

import com.exam.filter.AdminAuthFilter;
import com.exam.filter.StudentAuthFilter;
import com.exam.model.Admin;
import com.exam.service.AdminService;
import com.exam.service.AdminService.AuthResult;
import com.exam.service.AdminService.AuthStatus;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminServletsTest {

    @Test
    void loginGetForwardsWithoutCreatingSessionWhenUnauthenticated() throws ServletException, IOException {
        AdminService service = mock(AdminService.class);
        AdminLoginServlet servlet = new AdminLoginServlet(service);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getSession(false)).thenReturn(null);
        when(req.getRequestDispatcher("/WEB-INF/views/admin/login.jsp")).thenReturn(dispatcher);

        servlet.doGet(req, resp);

        verify(req, never()).getSession(true);
        verify(req, never()).getSession();
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void loginPostRejectsInvalidCredentialsWithoutCreatingSession() throws ServletException, IOException {
        AdminService service = mock(AdminService.class);
        when(service.authenticate("testadmin", "wrong")).thenReturn(
                new AuthResult(AuthStatus.INVALID_CREDENTIALS, null, "Invalid username or password."));

        AdminLoginServlet servlet = new AdminLoginServlet(service);
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getParameter("username")).thenReturn("testadmin");
        when(req.getParameter("password")).thenReturn("wrong");
        when(req.getRequestDispatcher("/WEB-INF/views/admin/login.jsp")).thenReturn(dispatcher);

        servlet.doPost(req, resp);

        verify(req, never()).getSession(true);
        verify(req, never()).getSession();
        verify(req).setAttribute("errorMessage", "Invalid username or password.");
        verify(req).setAttribute("enteredUsername", "testadmin");
        verify(dispatcher).forward(req, resp);
    }

    @Test
    void loginPostRegeneratesSessionStoresOnlyIdAndUsernameAndRedirects() throws ServletException, IOException {
        AdminService service = mock(AdminService.class);
        Admin admin = new Admin(5, "testadmin", "$2a$12$hash", Timestamp.from(Instant.now()));
        when(service.authenticate("testadmin", "SamplePass#2026"))
                .thenReturn(new AuthResult(AuthStatus.SUCCESS, admin, null));

        AdminLoginServlet servlet = new AdminLoginServlet(service);
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession oldSession = mock(HttpSession.class);
        HttpSession newSession = mock(HttpSession.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getParameter("username")).thenReturn("testadmin");
        when(req.getParameter("password")).thenReturn("SamplePass#2026");
        when(req.getSession(false)).thenReturn(oldSession);
        when(req.getSession(true)).thenReturn(newSession);

        servlet.doPost(req, resp);

        verify(oldSession).invalidate();
        verify(newSession).setMaxInactiveInterval(1800);
        verify(newSession).setAttribute(AdminAuthFilter.SESSION_ADMIN_ID, 5);
        verify(newSession).setAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME, "testadmin");
        verify(newSession, never()).setAttribute(anyString(), org.mockito.ArgumentMatchers.eq("$2a$12$hash"));
        verify(resp).sendRedirect("/OnlineExaminationSystem/admin/dashboard");
    }

    @Test
    void dashboardGetForwardsWhenAuthenticatedAndRedirectsWhenNot() throws ServletException, IOException {
        AdminDashboardServlet servlet = new AdminDashboardServlet();

        HttpServletRequest unauthReq = mock(HttpServletRequest.class);
        HttpServletResponse unauthResp = mock(HttpServletResponse.class);
        when(unauthReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(unauthReq.getSession(false)).thenReturn(null);

        servlet.doGet(unauthReq, unauthResp);
        verify(unauthResp).sendRedirect("/OnlineExaminationSystem/admin/login");

        HttpServletRequest authReq = mock(HttpServletRequest.class);
        HttpServletResponse authResp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(authReq.getSession(false)).thenReturn(session);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID)).thenReturn(5);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME)).thenReturn("testadmin");
        when(authReq.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp")).thenReturn(dispatcher);

        servlet.doGet(authReq, authResp);
        verify(authReq).setAttribute("adminUsername", "testadmin");
        verify(dispatcher).forward(authReq, authResp);
    }

    @Test
    void logoutPostInvalidatesSessionAndRedirectsToLogin() throws ServletException, IOException {
        AdminLogoutServlet servlet = new AdminLogoutServlet();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getSession(false)).thenReturn(session);

        servlet.doPost(req, resp);

        verify(session).invalidate();
        verify(resp).sendRedirect("/OnlineExaminationSystem/admin/login?logout=1");
    }

    @Test
    void loginPostAndLogoutPostPreserveActiveStudentSession() throws ServletException, IOException {
        AdminService service = mock(AdminService.class);
        Admin admin = new Admin(5, "testadmin", "$2a$12$hash", Timestamp.from(Instant.now()));
        when(service.authenticate("testadmin", "SamplePass#2026"))
                .thenReturn(new AuthResult(AuthStatus.SUCCESS, admin, null));

        AdminLoginServlet loginServlet = new AdminLoginServlet(service);
        HttpServletRequest loginReq = mock(HttpServletRequest.class);
        HttpServletResponse loginResp = mock(HttpServletResponse.class);
        HttpSession sharedSession = mock(HttpSession.class);

        when(loginReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(loginReq.getParameter("username")).thenReturn("testadmin");
        when(loginReq.getParameter("password")).thenReturn("SamplePass#2026");
        when(loginReq.getSession(false)).thenReturn(sharedSession);
        when(sharedSession.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(12);
        when(sharedSession.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student1");
        when(sharedSession.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Student One");

        loginServlet.doPost(loginReq, loginResp);

        verify(sharedSession, never()).invalidate();
        verify(loginReq).changeSessionId();
        verify(sharedSession).setAttribute(AdminAuthFilter.SESSION_ADMIN_ID, 5);
        verify(sharedSession).setAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME, "testadmin");
        verify(loginResp).sendRedirect("/OnlineExaminationSystem/admin/dashboard");

        AdminLogoutServlet logoutServlet = new AdminLogoutServlet();
        HttpServletRequest logoutReq = mock(HttpServletRequest.class);
        HttpServletResponse logoutResp = mock(HttpServletResponse.class);
        when(logoutReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(logoutReq.getSession(false)).thenReturn(sharedSession);

        logoutServlet.doPost(logoutReq, logoutResp);

        verify(sharedSession, never()).invalidate();
        verify(sharedSession).removeAttribute(AdminAuthFilter.SESSION_ADMIN_ID);
        verify(sharedSession).removeAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME);
        verify(logoutReq).changeSessionId();
        verify(logoutResp).sendRedirect("/OnlineExaminationSystem/admin/login?logout=1");
    }
}
