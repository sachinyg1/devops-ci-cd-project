package com.sachinyadav.feedback.service;

import com.sachinyadav.feedback.model.Feedback;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory feedback store.
 *
 * Data is kept in a thread-safe list for the lifetime of the application.
 * A database can replace this class later without changing the servlets.
 */
public class FeedbackService {

    private final CopyOnWriteArrayList<Feedback> feedbackStore = new CopyOnWriteArrayList<>();

    /** Shared instance used by the servlets. */
    private static final FeedbackService INSTANCE = createSeeded();

    public FeedbackService() {
    }

    public static FeedbackService getInstance() {
        return INSTANCE;
    }

    private static FeedbackService createSeeded() {
        FeedbackService service = new FeedbackService();
        service.seedSampleData();
        return service;
    }

    /**
     * Validates and stores a feedback entry.
     *
     * @throws IllegalArgumentException if the input is invalid; the message
     *                                  lists every validation problem found
     */
    public Feedback add(String name, String email, String message, int rating) {
        List<String> errors = Feedback.validate(name, email, message, rating);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errors));
        }
        Feedback feedback = new Feedback(name, email, message, rating);
        feedbackStore.add(feedback);
        return feedback;
    }

    /** All feedback, newest first. */
    public List<Feedback> list() {
        List<Feedback> copy = new ArrayList<>(feedbackStore);
        Collections.reverse(copy);
        return copy;
    }

    public int count() {
        return feedbackStore.size();
    }

    /** Average rating rounded to one decimal place; 0.0 when there is no feedback. */
    public double averageRating() {
        if (feedbackStore.isEmpty()) {
            return 0.0;
        }
        double sum = 0;
        for (Feedback feedback : feedbackStore) {
            sum += feedback.getRating();
        }
        double average = sum / feedbackStore.size();
        return Math.round(average * 10.0) / 10.0;
    }

    /** Removes all entries. Mainly used by tests. */
    public void clear() {
        feedbackStore.clear();
    }

    private void seedSampleData() {
        feedbackStore.add(new Feedback("Priya Sharma", "priya.sharma@example.com",
                "The DevOps practical sessions were very clear and the Jenkins lab helped me understand pipelines.",
                5, LocalDateTime.of(2026, 1, 12, 10, 30)));
        feedbackStore.add(new Feedback("Rahul Verma", "rahul.verma@example.com",
                "Good course overall. More hands-on time with Tomcat deployment would make it even better.",
                4, LocalDateTime.of(2026, 1, 18, 14, 15)));
        feedbackStore.add(new Feedback("Ananya Gupta", "ananya.gupta@example.com",
                "Maven build lifecycle was explained with real examples. The assignment structure is well organised.",
                5, LocalDateTime.of(2026, 2, 3, 9, 45)));
        feedbackStore.add(new Feedback("Vikram Singh", "vikram.singh@example.com",
                "Sessions are useful, but the pace during the Git branching topic felt a little fast.",
                3, LocalDateTime.of(2026, 2, 10, 16, 20)));
        feedbackStore.add(new Feedback("Sneha Patel", "sneha.patel@example.com",
                "Loved the end-to-end CI/CD demo. Deploying the WAR file to Tomcat myself gave me real confidence.",
                5, LocalDateTime.of(2026, 2, 21, 11, 5)));
    }
}
