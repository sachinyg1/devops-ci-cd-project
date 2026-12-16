package com.sachinyadav.feedback.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A single student feedback entry.
 */
public class Feedback {

    private final String name;
    private final String email;
    private final String message;
    private final int rating;
    private final LocalDateTime createdAt;

    public Feedback(String name, String email, String message, int rating) {
        this(name, email, message, rating, LocalDateTime.now());
    }

    public Feedback(String name, String email, String message, int rating, LocalDateTime createdAt) {
        this.name = name == null ? "" : name.trim();
        this.email = email == null ? "" : email.trim();
        this.message = message == null ? "" : message.trim();
        this.rating = rating;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getMessage() {
        return message;
    }

    public int getRating() {
        return rating;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Validates raw form input.
     *
     * @return list of human-readable error messages; empty means the input is valid
     */
    public static List<String> validate(String name, String email, String message, int rating) {
        List<String> errors = new ArrayList<>();

        if (name == null || name.trim().isEmpty()) {
            errors.add("Name is required.");
        }

        if (email == null || email.trim().isEmpty()) {
            errors.add("Email is required.");
        } else {
            String trimmed = email.trim();
            int atIndex = trimmed.indexOf('@');
            int dotIndex = trimmed.lastIndexOf('.');
            if (atIndex <= 0 || dotIndex <= atIndex + 1 || dotIndex == trimmed.length() - 1) {
                errors.add("Please enter a valid email address.");
            }
        }

        if (message == null || message.trim().length() < 5) {
            errors.add("Feedback message must be at least 5 characters long.");
        }

        if (rating < 1 || rating > 5) {
            errors.add("Rating must be between 1 and 5.");
        }

        return errors;
    }

    public boolean isValid() {
        return validate(name, email, message, rating).isEmpty();
    }

    @Override
    public String toString() {
        return "Feedback{name='" + name + "', email='" + email + "', rating=" + rating
                + ", createdAt=" + createdAt + "}";
    }
}
