package com.exam.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentAuthFilterTest {

    @Test
    void allowsLoginAndRegisterWithoutSession() throws IOException, ServletException {
        StudentAuthFilter filter = new StudentAuthFilter();

        for (String publicPath : new String[]{"/student/login", "/student/register"}) {
            HttpServletRequest req = mock(HttpServletRequest.class);
            HttpServletResponse resp = mock(HttpServletResponse.class);
            FilterChain chain = mock(FilterChain.class);

            when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
            when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem" + publicPath);

            filter.doFilter(req, resp, chain);

            verify(chain).doFilter(req, resp);
            verify(resp).setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            verify(req, never()).getSession(true);
        }
    }

    @Test
    void redirectsUnauthenticatedAndAdminOnlySessionsToStudentLogin() throws IOException, ServletException {
        StudentAuthFilter filter = new StudentAuthFilter();

        HttpServletRequest noSessionReq = mock(HttpServletRequest.class);
        HttpServletResponse noSessionResp = mock(HttpServletResponse.class);
        FilterChain noSessionChain = mock(FilterChain.class);

        when(noSessionReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(noSessionReq.getRequestURI()).thenReturn("/OnlineExaminationSystem/student/dashboard");
        when(noSessionReq.getSession(false)).thenReturn(null);

        filter.doFilter(noSessionReq, noSessionResp, noSessionChain);
        verify(noSessionResp).sendRedirect("/OnlineExaminationSystem/student/login");
        verify(noSessionChain, never()).doFilter(noSessionReq, noSessionResp);

        HttpServletRequest adminReq = mock(HttpServletRequest.class);
        HttpServletResponse adminResp = mock(HttpServletResponse.class);
        HttpSession adminSession = mock(HttpSession.class);
        FilterChain adminChain = mock(FilterChain.class);

        when(adminReq.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(adminReq.getRequestURI()).thenReturn("/OnlineExaminationSystem/student/dashboard");
        when(adminReq.getSession(false)).thenReturn(adminSession);
        when(adminSession.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID)).thenReturn(1);

        filter.doFilter(adminReq, adminResp, adminChain);
        verify(adminResp).sendRedirect("/OnlineExaminationSystem/student/login");
        verify(adminChain, never()).doFilter(adminReq, adminResp);
    }

    @Test
    void allowsAuthenticatedStudentThroughFilter() throws IOException, ServletException {
        StudentAuthFilter filter = new StudentAuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem/student/dashboard");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(15);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student01");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Test Student");

        filter.doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
    }

    @Test
    void blocksUnauthenticatedAccessToExamInterface() throws IOException, ServletException {
        StudentAuthFilter filter = new StudentAuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem/student/exam/take");
        when(req.getSession(false)).thenReturn(null);

        filter.doFilter(req, resp, chain);

        verify(resp).sendRedirect("/OnlineExaminationSystem/student/login");
        verify(chain, never()).doFilter(req, resp);
    }
}
