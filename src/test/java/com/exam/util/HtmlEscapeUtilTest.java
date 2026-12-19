package com.exam.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HtmlEscapeUtilTest {

    @Test
    void escapesHtmlSpecialCharacters() {
        String raw = "<script>alert('xss' & \"1\")</script>";
        String expected = "&lt;script&gt;alert(&#39;xss&#39; &amp; &quot;1&quot;)&lt;/script&gt;";
        assertEquals(expected, HtmlEscapeUtil.escapeHtml(raw));
    }

    @Test
    void returnsEmptyStringForNullInput() {
        assertEquals("", HtmlEscapeUtil.escapeHtml(null));
    }
}
