package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SectionTest {

    @Test
    @DisplayName("Section stores dimensions, indices, and preview timers")
    void testSectionInitialization() {
        Section section = new Section(1, 10, 5, 20, 15, 5.0f);

        assertEquals(1, section.getSectionIndex());
        assertEquals(10, section.getStartX());
        assertEquals(5, section.getStartY());
        assertEquals(20, section.getWidth());
        assertEquals(15, section.getHeight());
        assertEquals(30, section.getEndX());
        assertEquals(20, section.getEndY());
        assertEquals(5.0f, section.getPreviewDurationSeconds());
        assertFalse(section.isPreviewExpired());
    }

    @Test
    @DisplayName("contains(Position) accurately tests rectangular bounds")
    void testBoundingBoxContainment() {
        Section section = new Section(0, 0, 0, 10, 10, 5.0f);

        assertTrue(section.contains(new Position(0, 0)));
        assertTrue(section.contains(new Position(5, 5)));
        assertTrue(section.contains(new Position(9, 9)));

        assertFalse(section.contains(new Position(10, 10)));
        assertFalse(section.contains(new Position(-1, 5)));
        assertFalse(section.contains(new Position(5, -1)));
        assertFalse(section.contains((Position) null));
    }

    @Test
    @DisplayName("previewExpired state can be transitioned")
    void testExpiration() {
        Section section = new Section(0, 0, 0, 10, 10, 5.0f);
        section.setPreviewExpired(true);
        assertTrue(section.isPreviewExpired());
    }
}
