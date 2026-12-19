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
 * Protects all {@code /student/*} routes except {@code /student/login} and {@code /student/register}.
 * Redirects unauthenticated users to student login and prevents browser caching of protected pages.
 */
@WebFilter(filterName = "StudentAuthFilter", urlPatterns = {"/student/*"})
public class StudentAuthFilter implements Filter {

    public static final String SESSION_STUDENT_ID = "studentId";
    public static final String SESSION_STUDENT_USERNAME = "studentUsername";
    public static final String SESSION_STUDENT_FULL_NAME = "studentFullName";

    private static final String STUDENT_LOGIN_PATH = "/student/login";
    private static final String STUDENT_REGISTER_PATH = "/student/register";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        AdminAuthFilter.applyNoCacheHeaders(httpResponse);

        String contextPath = httpRequest.getContextPath();
        String path = extractNormalizedPath(httpRequest.getRequestURI(), contextPath);

        if (STUDENT_LOGIN_PATH.equals(path) || STUDENT_REGISTER_PATH.equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        if (isAuthenticatedStudent(session)) {
            chain.doFilter(request, response);
            return;
        }

        httpResponse.sendRedirect(contextPath + STUDENT_LOGIN_PATH);
    }

    public static boolean isAuthenticatedStudent(HttpSession session) {
        if (session == null) {
            return false;
        }
        Object studentId = session.getAttribute(SESSION_STUDENT_ID);
        Object studentUsername = session.getAttribute(SESSION_STUDENT_USERNAME);
        Object studentFullName = session.getAttribute(SESSION_STUDENT_FULL_NAME);
        return studentId instanceof Integer
                && studentUsername instanceof String username && !username.isBlank()
                && studentFullName instanceof String fullName && !fullName.isBlank();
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
