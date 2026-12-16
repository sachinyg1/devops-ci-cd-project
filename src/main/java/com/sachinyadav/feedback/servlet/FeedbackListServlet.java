package com.sachinyadav.feedback.servlet;

import com.sachinyadav.feedback.model.Feedback;
import com.sachinyadav.feedback.service.FeedbackService;
import com.sachinyadav.feedback.util.HtmlUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.format.DateTimeFormatter;
import java.util.List;

@WebServlet("/feedback-list")
public class FeedbackListServlet extends HttpServlet {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        FeedbackService service = FeedbackService.getInstance();
        List<Feedback> entries = service.list();
        String ctx = request.getContextPath();

        StringBuilder body = new StringBuilder();
        body.append("<section class=\"card\">\n");
        body.append("<h1>Student Feedback</h1>\n");
        body.append("<div class=\"stats\">");
        body.append("<div class=\"stat\"><span class=\"value\">").append(service.count())
                .append("</span><span class=\"label\">Total feedback</span></div>");
        body.append("<div class=\"stat\"><span class=\"value\">")
                .append(String.format("%.1f / 5", service.averageRating()))
                .append("</span><span class=\"label\">Average rating</span></div>");
        body.append("</div>\n");

        if (entries.isEmpty()) {
            body.append("<p>No feedback has been submitted yet. Be the first to share your experience.</p>\n");
        } else {
            body.append("<table>\n<thead><tr>")
                    .append("<th>Name</th><th>Feedback</th><th>Rating</th><th>Submitted</th>")
                    .append("</tr></thead>\n<tbody>\n");
            for (Feedback entry : entries) {
                body.append("<tr>");
                body.append("<td><strong>").append(HtmlUtil.escape(entry.getName())).append("</strong>")
                        .append("<br><span class=\"muted\">").append(HtmlUtil.escape(entry.getEmail()))
                        .append("</span></td>");
                body.append("<td>").append(HtmlUtil.escape(entry.getMessage())).append("</td>");
                body.append("<td><span class=\"stars\">").append(stars(entry.getRating()))
                        .append("</span><br><span class=\"muted\">").append(entry.getRating())
                        .append(" / 5</span></td>");
                body.append("<td>").append(entry.getCreatedAt().format(DATE_FORMAT)).append("</td>");
                body.append("</tr>\n");
            }
            body.append("</tbody>\n</table>\n");
        }

        body.append("<p style=\"margin-top:22px;\"><a class=\"btn\" href=\"").append(ctx)
                .append("/feedback\">Give Feedback</a></p>\n");
        body.append("</section>\n");

        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.print(HtmlUtil.page("View Feedback", ctx, body.toString()));
        }
    }

    private static String stars(int rating) {
        StringBuilder out = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            out.append(i <= rating ? "&#9733;" : "&#9734;");
        }
        return out.toString();
    }
}
