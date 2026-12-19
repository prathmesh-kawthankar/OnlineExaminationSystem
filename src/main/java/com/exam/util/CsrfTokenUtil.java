package com.exam.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cryptographic per-session CSRF token generator and constant-time validator.
 */
public final class CsrfTokenUtil {

    public static final String SESSION_CSRF_TOKEN = "oesCsrfToken";
    public static final String PARAM_CSRF_TOKEN = "_csrf";
    public static final String HEADER_CSRF_TOKEN = "X-CSRF-Token";
    public static final String COOKIE_CSRF_TOKEN = "OES-CSRF-TOKEN";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTE_LENGTH = 32;

    private CsrfTokenUtil() {
    }

    public static String getOrCreateToken(HttpSession session) {
        if (session == null) {
            throw new IllegalArgumentException("Session must not be null.");
        }
        Object existing = session.getAttribute(SESSION_CSRF_TOKEN);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_CSRF_TOKEN, token);
        return token;
    }

    public static boolean isValidToken(HttpSession session, String candidateToken) {
        if (session == null || candidateToken == null || candidateToken.isBlank()) {
            return false;
        }
        Object storedObj = session.getAttribute(SESSION_CSRF_TOKEN);
        if (!(storedObj instanceof String stored) || stored.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                candidateToken.trim().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Resolves the current session CSRF token without creating an anonymous session.
     */
    public static String resolveToken(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        Object requestToken = request.getAttribute(SESSION_CSRF_TOKEN);
        if (requestToken instanceof String token && !token.isBlank()) {
            return token;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return "";
        }
        return getOrCreateToken(session);
    }

    /**
     * Renders a hidden CSRF form input using the active session token, or empty string if unauthenticated.
     */
    public static String hiddenInput(HttpServletRequest request) {
        String token = resolveToken(request);
        if (token.isBlank()) {
            return "";
        }
        return "<input type=\"hidden\" name=\"" + PARAM_CSRF_TOKEN + "\" value=\""
                + HtmlEscapeUtil.escapeHtml(token) + "\">";
    }
}
