package com.sachinyadav.feedback;

import com.sachinyadav.feedback.model.Feedback;
import com.sachinyadav.feedback.service.FeedbackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeedbackServiceTest {

    private FeedbackService service;

    @BeforeEach
    void setUp() {
        service = new FeedbackService();
    }

    @Test
    void addValidFeedbackStoresIt() {
        Feedback saved = service.add("Priya Sharma", "priya@example.com",
                "The Jenkins pipeline lab was excellent.", 5);

        assertNotNull(saved);
        assertEquals("Priya Sharma", saved.getName());
        assertEquals(1, service.count());
        assertEquals(saved, service.list().get(0));
    }

    @Test
    void addRejectsInvalidEmail() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.add("Rahul Verma", "rahul-at-example", "Good course overall.", 4));

        assertTrue(ex.getMessage().contains("valid email"));
        assertEquals(0, service.count());
    }

    @Test
    void addRejectsRatingOutOfRange() {
        assertThrows(IllegalArgumentException.class, () ->
                service.add("Ananya Gupta", "ananya@example.com", "Very helpful sessions.", 6));
        assertThrows(IllegalArgumentException.class, () ->
                service.add("Ananya Gupta", "ananya@example.com", "Very helpful sessions.", 0));
        assertEquals(0, service.count());
    }

    @Test
    void addRejectsEmptyNameAndShortMessage() {
        assertThrows(IllegalArgumentException.class, () ->
                service.add("  ", "someone@example.com", "This message is long enough.", 4));
        assertThrows(IllegalArgumentException.class, () ->
                service.add("Vikram Singh", "vikram@example.com", "Ok", 4));
        assertEquals(0, service.count());
    }

    @Test
    void averageRatingIsCalculatedCorrectly() {
        service.add("Student One", "one@example.com", "Great practical sessions.", 5);
        service.add("Student Two", "two@example.com", "Good, some topics were fast.", 4);
        service.add("Student Three", "three@example.com", "Average experience overall.", 3);

        assertEquals(4.0, service.averageRating(), 0.001);
    }

    @Test
    void averageRatingIsZeroWhenEmpty() {
        assertEquals(0.0, service.averageRating(), 0.001);
        assertEquals(0, service.count());
    }

    @Test
    void listReturnsNewestFirstAndCountMatches() {
        service.add("First Student", "first@example.com", "First feedback message.", 4);
        service.add("Second Student", "second@example.com", "Second feedback message.", 5);

        List<Feedback> entries = service.list();
        assertEquals(2, service.count());
        assertEquals("Second Student", entries.get(0).getName());
        assertEquals("First Student", entries.get(1).getName());
    }
}
