package com.exam.util;

/**
 * Escapes user-controlled text before rendering in HTML/JSP contexts to prevent XSS.
 */
public final class HtmlEscapeUtil {

    private HtmlEscapeUtil() {
        // Utility class; prevent instantiation.
    }

    /**
     * Escapes HTML special characters ({@code &}, {@code <}, {@code >}, {@code "}, {@code '}).
     *
     * @param input raw string (may be {@code null})
     * @return HTML-escaped string, or empty string if {@code input} is {@code null}
     */
    public static String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            switch (ch) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&#39;");
                default -> escaped.append(ch);
            }
        }
        return escaped.toString();
    }
}
