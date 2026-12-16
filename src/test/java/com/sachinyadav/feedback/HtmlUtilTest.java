package com.sachinyadav.feedback;

import com.sachinyadav.feedback.util.HtmlUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HtmlUtilTest {

    @Test
    void escapesScriptTag() {
        String escaped = HtmlUtil.escape("<script>alert('xss')</script>");

        assertFalse(escaped.contains("<script>"));
        assertTrue(escaped.contains("&lt;script&gt;"));
        assertTrue(escaped.contains("&#x27;xss&#x27;"));
    }

    @Test
    void escapesAmpersandQuotesAndAngleBrackets() {
        assertEquals("Tom &amp; Jerry", HtmlUtil.escape("Tom & Jerry"));
        assertEquals("&quot;quoted&quot;", HtmlUtil.escape("\"quoted\""));
        assertEquals("5 &gt; 3 and 2 &lt; 4", HtmlUtil.escape("5 > 3 and 2 < 4"));
    }

    @Test
    void handlesNullAndPlainText() {
        assertEquals("", HtmlUtil.escape(null));
        assertEquals("Plain feedback text", HtmlUtil.escape("Plain feedback text"));
    }

    @Test
    void pageContainsTitleAndNavigationLinks() {
        String html = HtmlUtil.page("Home", "/student-feedback-portal", "<p>Hello</p>");

        assertTrue(html.contains("<title>Home - Student Feedback Portal</title>"));
        assertTrue(html.contains("/student-feedback-portal/feedback"));
        assertTrue(html.contains("/student-feedback-portal/feedback-list"));
        assertTrue(html.contains("<p>Hello</p>"));
    }
}
