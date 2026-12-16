package com.sachinyadav.feedback;

import com.sachinyadav.feedback.model.Feedback;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeedbackValidationTest {

    @Test
    void validInputHasNoErrors() {
        List<String> errors = Feedback.validate(
                "Sneha Patel", "sneha.patel@example.com", "Loved the CI/CD demo session.", 5);
        assertTrue(errors.isEmpty());
    }

    @Test
    void emptyNameIsRejected() {
        List<String> errors = Feedback.validate(
                "", "sneha@example.com", "Loved the CI/CD demo session.", 5);
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("Name"));
    }

    @Test
    void emailWithoutAtSignOrDotIsRejected() {
        assertFalse(Feedback.validate("Test User", "testexample.com",
                "A sufficiently long message.", 4).isEmpty());
        assertFalse(Feedback.validate("Test User", "test@example",
                "A sufficiently long message.", 4).isEmpty());
        assertFalse(Feedback.validate("Test User", "@example.com",
                "A sufficiently long message.", 4).isEmpty());
    }

    @Test
    void shortMessageAndBadRatingAreBothReported() {
        List<String> errors = Feedback.validate("Test User", "test@example.com", "Hi", 9);
        assertEquals(2, errors.size());
    }

    @Test
    void feedbackObjectReportsValidity() {
        Feedback valid = new Feedback("Karan Mehta", "karan@example.com",
                "Tomcat deployment practice was very useful.", 4);
        Feedback invalid = new Feedback("", "not-an-email", "x", 0);

        assertTrue(valid.isValid());
        assertFalse(invalid.isValid());
        assertEquals("Karan Mehta", valid.getName());
        assertEquals(4, valid.getRating());
    }
}
