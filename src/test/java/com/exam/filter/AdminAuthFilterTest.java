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

class AdminAuthFilterTest {

    @Test
    void allowsLoginPathWithoutSession() throws IOException, ServletException {
        AdminAuthFilter filter = new AdminAuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem/admin/login");

        filter.doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
        verify(resp).setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        verify(req, never()).getSession(true);
    }

    @Test
    void redirectsUnauthenticatedDashboardRequestToLogin() throws IOException, ServletException {
        AdminAuthFilter filter = new AdminAuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem/admin/dashboard");
        when(req.getSession(false)).thenReturn(null);

        filter.doFilter(req, resp, chain);

        verify(resp).sendRedirect("/OnlineExaminationSystem/admin/login");
        verify(chain, never()).doFilter(req, resp);
    }

    @Test
    void allowsAuthenticatedAdminToAccessDashboard() throws IOException, ServletException {
        AdminAuthFilter filter = new AdminAuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem/admin/dashboard");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID)).thenReturn(1);
        when(session.getAttribute(AdminAuthFilter.SESSION_ADMIN_USERNAME)).thenReturn("testadmin");

        filter.doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
    }

    @Test
    void blocksStudentSessionFromAccessingAdminQuestionBank() throws IOException, ServletException {
        AdminAuthFilter filter = new AdminAuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession studentSession = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getContextPath()).thenReturn("/OnlineExaminationSystem");
        when(req.getRequestURI()).thenReturn("/OnlineExaminationSystem/admin/questions");
        when(req.getSession(false)).thenReturn(studentSession);
        when(studentSession.getAttribute(StudentAuthFilter.SESSION_STUDENT_ID)).thenReturn(15);

        filter.doFilter(req, resp, chain);

        verify(resp).sendRedirect("/OnlineExaminationSystem/admin/login");
        verify(chain, never()).doFilter(req, resp);
    }
}
