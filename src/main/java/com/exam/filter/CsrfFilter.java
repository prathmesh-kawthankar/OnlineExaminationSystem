package com.exam.filter;

import com.exam.util.CsrfTokenUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Enforces synchronizer-token CSRF validation for authenticated state-changing requests
 * without creating pre-authentication HTTP sessions.
 */
@WebFilter(filterName = "CsrfFilter", urlPatterns = {"/admin/*", "/student/*"})
public class CsrfFilter implements Filter {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final Set<String> PUBLIC_AUTH_PATHS = Set.of(
            "/admin/login",
            "/student/login",
            "/student/register"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        HttpSession session = httpRequest.getSession(false);
        boolean authenticated = AdminAuthFilter.isAuthenticatedAdmin(session)
                || StudentAuthFilter.isAuthenticatedStudent(session);

        if (!authenticated) {
            chain.doFilter(request, response);
            return;
        }

        String token = CsrfTokenUtil.getOrCreateToken(session);
        httpRequest.setAttribute(CsrfTokenUtil.SESSION_CSRF_TOKEN, token);

        String path = extractNormalizedPath(httpRequest.getRequestURI(), httpRequest.getContextPath());
        String method = httpRequest.getMethod() == null ? "GET" : httpRequest.getMethod().toUpperCase();
        if (SAFE_METHODS.contains(method) || PUBLIC_AUTH_PATHS.contains(path)) {
            syncCsrfCookie(httpRequest, httpResponse, token);
            chain.doFilter(request, response);
            return;
        }

        String submittedToken = httpRequest.getHeader(CsrfTokenUtil.HEADER_CSRF_TOKEN);
        if (submittedToken == null || submittedToken.isBlank()) {
            submittedToken = httpRequest.getParameter(CsrfTokenUtil.PARAM_CSRF_TOKEN);
        }

        if (!CsrfTokenUtil.isValidToken(session, submittedToken)) {
            httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
            return;
        }

        syncCsrfCookie(httpRequest, httpResponse, token);
        chain.doFilter(request, response);
    }

    private static void syncCsrfCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        Cookie cookie = new Cookie(CsrfTokenUtil.COOKIE_CSRF_TOKEN, token);
        String contextPath = request.getContextPath();
        cookie.setPath((contextPath == null || contextPath.isEmpty()) ? "/" : contextPath);
        cookie.setHttpOnly(false);
        cookie.setSecure(request.isSecure());
        response.addCookie(cookie);
    }

    private static String extractNormalizedPath(String requestUri, String contextPath) {
        if (requestUri == null) {
            return "";
        }
        String path = requestUri;
        if (contextPath != null && !contextPath.isEmpty() && requestUri.startsWith(contextPath)) {
            path = requestUri.substring(contextPath.length());
        }
        int semicolonIdx = path.indexOf(';');
        if (semicolonIdx >= 0) {
            path = path.substring(0, semicolonIdx);
        }
        return path;
    }
}
