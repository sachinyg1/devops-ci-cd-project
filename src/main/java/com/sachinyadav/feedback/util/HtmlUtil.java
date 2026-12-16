package com.sachinyadav.feedback.util;

/**
 * Small HTML helpers: escaping user input (XSS protection) and the shared page shell.
 */
public final class HtmlUtil {

    private HtmlUtil() {
        // utility class
    }

    /**
     * Escapes characters that have special meaning in HTML so user input
     * can be rendered safely.
     */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#x27;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Wraps page body HTML in the common layout (dark blue header, card content).
     *
     * @param title       page title (already trusted, still escaped)
     * @param contextPath web application context path, e.g. /student-feedback-portal
     * @param bodyHtml    trusted HTML built by the servlet (user data must be escaped first)
     */
    public static String page(String title, String contextPath, String bodyHtml) {
        String ctx = contextPath == null ? "" : contextPath;
        return "<!DOCTYPE html>\n"
                + "<html lang=\"en\">\n"
                + "<head>\n"
                + "<meta charset=\"UTF-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n"
                + "<title>" + escape(title) + " - Student Feedback Portal</title>\n"
                + "<style>\n"
                + css()
                + "</style>\n"
                + "</head>\n"
                + "<body>\n"
                + "<header class=\"site-header\">\n"
                + "  <div class=\"header-inner\">\n"
                + "    <a class=\"brand\" href=\"" + ctx + "/home\">Student Feedback Portal</a>\n"
                + "    <nav>\n"
                + "      <a href=\"" + ctx + "/home\">Home</a>\n"
                + "      <a href=\"" + ctx + "/feedback\">Give Feedback</a>\n"
                + "      <a href=\"" + ctx + "/feedback-list\">View Feedback</a>\n"
                + "      <a href=\"" + ctx + "/health\">Health</a>\n"
                + "    </nav>\n"
                + "  </div>\n"
                + "</header>\n"
                + "<main class=\"container\">\n"
                + bodyHtml
                + "\n</main>\n"
                + "<footer class=\"site-footer\">Student Feedback Portal &middot; DevOps CI/CD Project &middot; Sachin Yadav</footer>\n"
                + "</body>\n"
                + "</html>\n";
    }

    private static String css() {
        return """
                * { box-sizing: border-box; margin: 0; padding: 0; }
                body { font-family: Arial, Helvetica, sans-serif; background: #eef2f7; color: #1f2937; min-height: 100vh; display: flex; flex-direction: column; }
                .site-header { background: #0b2a5b; color: #ffffff; box-shadow: 0 2px 6px rgba(0,0,0,0.25); }
                .header-inner { max-width: 960px; margin: 0 auto; padding: 16px 20px; display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; }
                .brand { color: #ffffff; font-size: 22px; font-weight: bold; text-decoration: none; }
                .site-header nav a { color: #cfe0f5; text-decoration: none; margin-left: 18px; font-size: 15px; }
                .site-header nav a:hover { color: #ffffff; text-decoration: underline; }
                .container { max-width: 960px; width: 100%; margin: 0 auto; padding: 32px 20px; flex: 1; }
                .card { background: #ffffff; border-radius: 10px; padding: 28px; box-shadow: 0 2px 10px rgba(11,42,91,0.10); margin-bottom: 24px; }
                h1 { color: #0b2a5b; font-size: 28px; margin-bottom: 12px; }
                h2 { color: #0b2a5b; font-size: 20px; margin-bottom: 10px; }
                p { line-height: 1.6; margin-bottom: 14px; }
                .stats { display: flex; flex-wrap: wrap; gap: 16px; margin: 20px 0; }
                .stat { flex: 1 1 180px; background: #e8eff9; border-left: 5px solid #0b2a5b; border-radius: 8px; padding: 16px; text-align: center; }
                .stat .value { display: block; font-size: 30px; font-weight: bold; color: #0b2a5b; }
                .stat .label { font-size: 14px; color: #475569; }
                .btn { display: inline-block; background: #0b2a5b; color: #ffffff; border: none; border-radius: 6px; padding: 12px 22px; font-size: 15px; text-decoration: none; cursor: pointer; margin-right: 10px; }
                .btn:hover { background: #123c7d; }
                .btn-secondary { background: #ffffff; color: #0b2a5b; border: 2px solid #0b2a5b; }
                .btn-secondary:hover { background: #e8eff9; }
                label { display: block; font-weight: bold; margin: 16px 0 6px; color: #0b2a5b; }
                input[type=text], input[type=email], select, textarea { width: 100%; padding: 11px 12px; border: 1px solid #b6c4d8; border-radius: 6px; font-size: 15px; font-family: inherit; }
                textarea { min-height: 120px; resize: vertical; }
                .errors { background: #fdecec; border: 1px solid #e57373; color: #8b1a1a; border-radius: 8px; padding: 14px 18px; margin-bottom: 18px; }
                .errors ul { margin-left: 18px; }
                .success { background: #e7f6ec; border: 1px solid #66bb6a; color: #1b5e20; border-radius: 8px; padding: 14px 18px; margin-bottom: 18px; }
                table { width: 100%; border-collapse: collapse; margin-top: 14px; }
                th { background: #0b2a5b; color: #ffffff; text-align: left; padding: 11px 12px; font-size: 14px; }
                td { padding: 11px 12px; border-bottom: 1px solid #dbe4f0; vertical-align: top; font-size: 14px; }
                tr:nth-child(even) td { background: #f4f8fc; }
                .stars { color: #f59e0b; letter-spacing: 2px; white-space: nowrap; }
                .muted { color: #64748b; font-size: 13px; }
                .site-footer { text-align: center; color: #64748b; font-size: 13px; padding: 18px 20px; }
                """;
    }
}
