package com.exam.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Protects all {@code /admin/*} routes except {@code /admin/login}.
 * Redirects unauthenticated users to the admin login page and disables browser caching
 * of protected pages so logged-out users cannot view them via Back navigation.
 */
@WebFilter(filterName = "AdminAuthFilter", urlPatterns = {"/admin/*"})
public class AdminAuthFilter implements Filter {

    public static final String SESSION_ADMIN_ID = "adminId";
    public static final String SESSION_ADMIN_USERNAME = "adminUsername";

    private static final String ADMIN_LOGIN_PATH = "/admin/login";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        applyNoCacheHeaders(httpResponse);

        String contextPath = httpRequest.getContextPath();
        String path = extractNormalizedPath(httpRequest.getRequestURI(), contextPath);

        if (ADMIN_LOGIN_PATH.equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        if (isAuthenticatedAdmin(session)) {
            chain.doFilter(request, response);
            return;
        }

        httpResponse.sendRedirect(contextPath + ADMIN_LOGIN_PATH);
    }

    public static boolean isAuthenticatedAdmin(HttpSession session) {
        if (session == null) {
            return false;
        }
        Object adminId = session.getAttribute(SESSION_ADMIN_ID);
        Object adminUsername = session.getAttribute(SESSION_ADMIN_USERNAME);
        return adminId instanceof Integer
                && adminUsername instanceof String username
                && !username.isBlank();
    }

    public static void applyNoCacheHeaders(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);
    }

    private static String extractNormalizedPath(String requestUri, String contextPath) {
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
