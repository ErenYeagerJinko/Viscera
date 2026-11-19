package com.viscera.engine.generation;

import com.viscera.engine.model.Section;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SectionGeneratorTest {

    @Test
    @DisplayName("Should return decreasing memory preview progression 5s, 4s, 3s, 2s")
    void testPreviewProgression() {
        SectionGenerator gen = new SectionGenerator(new SeededRandom(1L));

        assertEquals(5.0f, gen.calculatePreviewTime(0));
        assertEquals(4.0f, gen.calculatePreviewTime(1));
        assertEquals(3.0f, gen.calculatePreviewTime(2));
        assertEquals(2.0f, gen.calculatePreviewTime(3));
    }

    @Test
    @DisplayName("Should partition floor into exactly 4 valid non-empty sections")
    void testFloorPartitioning() {
        SectionGenerator gen = new SectionGenerator(new SeededRandom(42L));
        int width = 40;
        int height = 30;

        List<Section> sections = gen.partitionFloor(1, width, height);

        assertEquals(4, sections.size());
        for (int i = 0; i < 4; i++) {
            Section s = sections.get(i);
            assertEquals(i, s.getSectionIndex());
            assertTrue(s.getWidth() >= 2);
            assertTrue(s.getHeight() >= 2);
            assertTrue(s.getStartX() >= 0 && s.getEndX() <= width);
            assertTrue(s.getStartY() >= 0 && s.getEndY() <= height);
        }
    }

    @Test
    @DisplayName("Should throw exception when dimensions are smaller than minimum allowed")
    void testInvalidDimensions() {
        SectionGenerator gen = new SectionGenerator(new SeededRandom(1L));

        assertThrows(IllegalArgumentException.class, () -> gen.partitionFloor(1, 3, 10));
        assertThrows(IllegalArgumentException.class, () -> gen.partitionFloor(1, 10, 2));
    }
}
