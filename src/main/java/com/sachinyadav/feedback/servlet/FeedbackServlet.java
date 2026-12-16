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
import java.util.List;

@WebServlet("/feedback")
public class FeedbackServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        renderForm(request, response, List.of(), "", "", "", 5);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        String name = trim(request.getParameter("name"));
        String email = trim(request.getParameter("email"));
        String message = trim(request.getParameter("message"));
        int rating = parseRating(request.getParameter("rating"));

        List<String> errors = Feedback.validate(name, email, message, rating);
        if (!errors.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderForm(request, response, errors, name, email, message, rating);
            return;
        }

        FeedbackService.getInstance().add(name, email, message, rating);
        renderSuccess(request, response, name, rating);
    }

    private void renderForm(HttpServletRequest request, HttpServletResponse response,
                            List<String> errors, String name, String email, String message, int rating)
            throws IOException {
        String ctx = request.getContextPath();

        StringBuilder body = new StringBuilder();
        body.append("<section class=\"card\">\n");
        body.append("<h1>Give Your Feedback</h1>\n");
        body.append("<p>Tell us about your learning experience. All fields are required.</p>\n");

        if (!errors.isEmpty()) {
            body.append("<div class=\"errors\"><strong>Please fix the following:</strong><ul>");
            for (String error : errors) {
                body.append("<li>").append(HtmlUtil.escape(error)).append("</li>");
            }
            body.append("</ul></div>\n");
        }

        body.append("<form method=\"post\" action=\"").append(ctx).append("/feedback\">\n");
        body.append("<label for=\"name\">Full name</label>\n");
        body.append("<input type=\"text\" id=\"name\" name=\"name\" value=\"")
                .append(HtmlUtil.escape(name)).append("\" placeholder=\"e.g. Priya Sharma\">\n");

        body.append("<label for=\"email\">Email address</label>\n");
        body.append("<input type=\"email\" id=\"email\" name=\"email\" value=\"")
                .append(HtmlUtil.escape(email)).append("\" placeholder=\"e.g. priya@example.com\">\n");

        body.append("<label for=\"rating\">Overall rating</label>\n");
        body.append("<select id=\"rating\" name=\"rating\">\n");
        for (int value = 5; value >= 1; value--) {
            body.append("<option value=\"").append(value).append("\"");
            if (value == rating) {
                body.append(" selected");
            }
            body.append(">").append(value).append(value == 1 ? " star" : " stars").append("</option>\n");
        }
        body.append("</select>\n");

        body.append("<label for=\"message\">Your feedback</label>\n");
        body.append("<textarea id=\"message\" name=\"message\" placeholder=\"What did you like? What can we improve?\">")
                .append(HtmlUtil.escape(message)).append("</textarea>\n");

        body.append("<p style=\"margin-top:20px;\"><button type=\"submit\" class=\"btn\">Submit Feedback</button></p>\n");
        body.append("</form>\n</section>\n");

        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.print(HtmlUtil.page("Give Feedback", ctx, body.toString()));
        }
    }

    private void renderSuccess(HttpServletRequest request, HttpServletResponse response,
                               String name, int rating) throws IOException {
        String ctx = request.getContextPath();
        String body = """
                <section class="card">
                  <div class="success"><strong>Thank you, %s!</strong> Your feedback has been submitted successfully.</div>
                  <p>You rated your experience <strong>%d out of 5</strong>. Your response is now visible
                     on the feedback list and included in the average rating.</p>
                  <a class="btn" href="%s/feedback-list">View All Feedback</a>
                  <a class="btn btn-secondary" href="%s/home">Back to Home</a>
                </section>
                """.formatted(HtmlUtil.escape(name), rating, ctx, ctx);

        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.print(HtmlUtil.page("Thank You", ctx, body));
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static int parseRating(String value) {
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
