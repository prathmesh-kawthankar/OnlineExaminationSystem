package com.exam.filter;

import com.exam.util.CsrfTokenUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CsrfFilterTest {

    @Test
    void passesThroughUnauthenticatedRequestsWithoutCreatingSession() throws IOException, ServletException {
        CsrfFilter filter = new CsrfFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getSession(false)).thenReturn(null);

        filter.doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
        verify(req, never()).getSession(true);
    }

    @Test
    void rejectsAuthenticatedPostWithoutValidCsrfToken() throws IOException, ServletException {
        CsrfFilter filter = new CsrfFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID)).thenReturn(1);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME)).thenReturn("admin");
        when(session.getAttribute(CsrfTokenUtil.SESSION_CSRF_TOKEN)).thenReturn("expected-token-123");
        when(req.getMethod()).thenReturn("POST");
        when(req.getHeader(CsrfTokenUtil.HEADER_CSRF_TOKEN)).thenReturn(null);
        when(req.getParameter(CsrfTokenUtil.PARAM_CSRF_TOKEN)).thenReturn("wrong-token");

        filter.doFilter(req, resp, chain);

        verify(resp).sendError(eq(HttpServletResponse.SC_FORBIDDEN), anyString());
        verify(chain, never()).doFilter(req, resp);
    }

    @Test
    void allowsAuthenticatedPostWithValidCsrfTokenHeaderOrParameter() throws IOException, ServletException {
        CsrfFilter filter = new CsrfFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getSession(false)).thenReturn(session);
        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(5);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student01");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Test Student");
        when(session.getAttribute(CsrfTokenUtil.SESSION_CSRF_TOKEN)).thenReturn("valid-token-abc");
        when(req.getMethod()).thenReturn("POST");
        when(req.getHeader(CsrfTokenUtil.HEADER_CSRF_TOKEN)).thenReturn("valid-token-abc");

        filter.doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
    }

    @Test
    void allowsPublicAuthPostsWithoutCsrfTokenEvenWhenAnotherRoleIsAuthenticated()
            throws IOException, ServletException {
        CsrfFilter filter = new CsrfFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getSession(false)).thenReturn(session);
        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem/admin/login");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(5);
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_USERNAME)).thenReturn("student01");
        when(session.getAttribute(StudentAuthFilter.SESSION_STUDENT_FULL_NAME)).thenReturn("Test Student");
        when(session.getAttribute(CsrfTokenUtil.SESSION_CSRF_TOKEN)).thenReturn("student-csrf-token");
        when(req.getMethod()).thenReturn("POST");

        filter.doFilter(req, resp, chain);

        verify(resp, never()).sendError(eq(HttpServletResponse.SC_FORBIDDEN), anyString());
        verify(chain).doFilter(req, resp);
    }
}
