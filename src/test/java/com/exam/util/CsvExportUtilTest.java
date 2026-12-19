package com.exam.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvExportUtilTest {

    @Test
    void neutralizesSpreadsheetFormulaInjectionPrefixes() {
        assertEquals("'=SUM(A1:A2)", CsvExportUtil.escapeField("=SUM(A1:A2)"));
        assertEquals("'+cmd|' /C calc'!A0", CsvExportUtil.escapeField("+cmd|' /C calc'!A0"));
        assertEquals("'-2+3", CsvExportUtil.escapeField("-2+3"));
        assertEquals("\"'@SUM(1,1)\"", CsvExportUtil.escapeField("@SUM(1,1)"));
    }

    @Test
    void escapesCommasQuotesAndNullSafely() {
        assertEquals("", CsvExportUtil.escapeField(null));
        assertEquals("\"Doe, \"\"Jane\"\"\"", CsvExportUtil.escapeField("Doe, \"Jane\""));
        assertEquals("Regular Name", CsvExportUtil.escapeField("Regular Name"));
    }
}
