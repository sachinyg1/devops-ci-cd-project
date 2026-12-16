package com.sachinyadav.feedback.servlet;

import com.sachinyadav.feedback.service.FeedbackService;
import com.sachinyadav.feedback.util.HtmlUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/home")
public class HomeServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        FeedbackService service = FeedbackService.getInstance();
        String ctx = request.getContextPath();

        String body = """
                <section class="card">
                  <h1>Welcome to the Student Feedback Portal</h1>
                  <p>This portal collects feedback from students about their courses and training
                     sessions. Share what worked well, what can improve, and give an overall rating.
                     Every response helps us make the next batch better.</p>
                  <div class="stats">
                    <div class="stat">
                      <span class="value">%d</span>
                      <span class="label">Feedback received</span>
                    </div>
                    <div class="stat">
                      <span class="value">%.1f / 5</span>
                      <span class="label">Average rating</span>
                    </div>
                  </div>
                  <a class="btn" href="%s/feedback">Give Feedback</a>
                  <a class="btn btn-secondary" href="%s/feedback-list">View Feedback</a>
                </section>
                <section class="card">
                  <h2>How it works</h2>
                  <p>1. Fill in the short feedback form with your name, email, message and rating.</p>
                  <p>2. Your feedback appears instantly on the View Feedback page.</p>
                  <p>3. The average rating on this page updates with every new submission.</p>
                </section>
                """.formatted(service.count(), service.averageRating(), ctx, ctx);

        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.print(HtmlUtil.page("Home", ctx, body));
        }
    }
}
