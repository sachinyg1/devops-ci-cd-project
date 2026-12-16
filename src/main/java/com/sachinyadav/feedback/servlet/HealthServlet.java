package com.sachinyadav.feedback.servlet;

import com.sachinyadav.feedback.service.FeedbackService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Health check endpoint used by the Jenkins pipeline and rollback scripts
 * to verify that a deployment is live.
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        FeedbackService service = FeedbackService.getInstance();

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("text/plain;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");

        try (PrintWriter out = response.getWriter()) {
            out.println("OK");
            out.println("{");
            out.println("  \"status\": \"UP\",");
            out.println("  \"application\": \"student-feedback-portal\",");
            out.println("  \"version\": \"1.0.0\",");
            out.println("  \"feedbackCount\": " + service.count() + ",");
            out.println("  \"averageRating\": " + String.format("%.1f", service.averageRating()) + ",");
            out.println("  \"timestamp\": \"" + LocalDateTime.now().format(TIMESTAMP_FORMAT) + "\"");
            out.println("}");
        }
    }
}
