package com.viscera.engine.generation;

import com.viscera.engine.model.Section;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Procedurally partitions a floor matrix into 4 sequential topological sections.
 * Each section has a bounded rectangular area and a declining memory preview timer:
 * Section 0: 5.0s
 * Section 1: 4.0s
 * Section 2: 3.0s
 * Section 3: 2.0s
 */
public class SectionGenerator {

    private final SeededRandom random;

    public SectionGenerator(SeededRandom random) {
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    /**
     * Computes the memory preview duration in seconds for a section index.
     * Guaranteed progression: 5.0s, 4.0s, 3.0s, 2.0s (min 1.5s).
     *
     * @param sectionIndex 0-based section index
     * @return preview duration in seconds
     */
    public float calculatePreviewTime(int sectionIndex) {
        return switch (sectionIndex) {
            case 0 -> 5.0f;
            case 1 -> 4.0f;
            case 2 -> 3.0f;
            default -> 2.0f;
        };
    }

    /**
     * Partitions the floor into 4 contiguous, non-overlapping sections spanning the full matrix.
     * Uses a 2x2 quadrant layout with pseudo-random jitter around the midpoints.
     *
     * @param floorNum 1-based floor index
     * @param width    total floor width in tiles
     * @param height   total floor height in tiles
     * @return ordered list of exactly 4 Section objects
     */
    public List<Section> partitionFloor(int floorNum, int width, int height) {
        if (width < 4 || height < 4) {
            throw new IllegalArgumentException("Width and height must be at least 4 to partition: " + width + "x" + height);
        }

        // Calculate midpoints with bounded jitter
        int midX = width / 2;
        int midY = height / 2;

        int jitterRangeX = Math.max(1, width / 8);
        int jitterRangeY = Math.max(1, height / 8);

        int splitX = midX + (random.nextInt(jitterRangeX * 2 + 1) - jitterRangeX);
        int splitY = midY + (random.nextInt(jitterRangeY * 2 + 1) - jitterRangeY);

        // Clamp split points to guarantee every section has minimum size of 2x2
        splitX = Math.max(2, Math.min(width - 2, splitX));
        splitY = Math.max(2, Math.min(height - 2, splitY));

        List<Section> sections = new ArrayList<>(4);

        // Section 0: Top-Left (Entrance / Starting zone)
        sections.add(new Section(0, 0, 0, splitX, splitY, calculatePreviewTime(0)));

        // Section 1: Top-Right
        sections.add(new Section(1, splitX, 0, width - splitX, splitY, calculatePreviewTime(1)));

        // Section 2: Bottom-Left
        sections.add(new Section(2, 0, splitY, splitX, height - splitY, calculatePreviewTime(2)));

        // Section 3: Bottom-Right (Exit / Objective zone)
        sections.add(new Section(3, splitX, splitY, width - splitX, height - splitY, calculatePreviewTime(3)));

        return Collections.unmodifiableList(sections);
    }
}
