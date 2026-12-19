package com.exam.util;

/**
 * Utility for RFC-4180 CSV escaping with spreadsheet formula-injection neutralization.
 */
public final class CsvExportUtil {

    private CsvExportUtil() {
    }

    /**
     * Escapes a single CSV field and neutralizes formula prefixes ({@code =}, {@code +}, {@code -},
     * {@code @}, {@code \t}, {@code \r}) to protect against CSV/spreadsheet formula injection.
     *
     * @param value raw cell value (may be {@code null})
     * @return safe CSV-encoded cell string
     */
    public static String escapeField(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = value;
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                sanitized = "'" + sanitized;
            }
        }
        boolean needsQuotes = sanitized.contains(",")
                || sanitized.contains("\"")
                || sanitized.contains("\n")
                || sanitized.contains("\r")
                || sanitized.startsWith(" ")
                || sanitized.endsWith(" ");
        if (!needsQuotes) {
            return sanitized;
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }
}
