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
     * Partitions the floor into contiguous, non-overlapping sections spanning the full matrix.
     * Starts at Top-Right (Section 0) and scales section count with floor depth (4 on Floor 1,
     * 6 on Floors 2-3, 8 on Floors 4+).
     *
     * @param floorNum 1-based floor index
     * @param width    total floor width in tiles
     * @param height   total floor height in tiles
     * @return ordered list of Section objects
     */
    public List<Section> partitionFloor(int floorNum, int width, int height) {
        if (width < 4 || height < 4) {
            throw new IllegalArgumentException("Width and height must be at least 4 to partition: " + width + "x" + height);
        }

        int cols = floorNum <= 1 ? 2 : (floorNum <= 3 ? 3 : 4);
        int rows = 2;

        int[] xBounds = new int[cols + 1];
        xBounds[0] = 0;
        xBounds[cols] = width;
        for (int c = 1; c < cols; c++) {
            int base = (width * c) / cols;
            int jitter = Math.max(1, width / (cols * 4));
            int split = base + (random.nextInt(jitter * 2 + 1) - jitter);
            int minX = xBounds[c - 1] + 2;
            int maxX = width - (cols - c) * 2;
            xBounds[c] = Math.max(minX, Math.min(maxX, split));
        }

        int midY = height / 2;
        int jitterRangeY = Math.max(1, height / 8);
        int splitY = midY + (random.nextInt(jitterRangeY * 2 + 1) - jitterRangeY);
        splitY = Math.max(2, Math.min(height - 2, splitY));

        int[] yBounds = {0, splitY, height};
        List<Section> sections = new ArrayList<>(cols * rows);
        int idx = 0;

        // Order sections starting from Top-Right (r=0, c=cols-1 -> 0), then Bottom-Right -> Bottom-Left
        for (int r = 0; r < rows; r++) {
            int y = yBounds[r];
            int h = yBounds[r + 1] - y;
            for (int c = cols - 1; c >= 0; c--) {
                int x = xBounds[c];
                int w = xBounds[c + 1] - x;
                sections.add(new Section(idx, x, y, w, h, calculatePreviewTime(idx)));
                idx++;
            }
        }

        return Collections.unmodifiableList(sections);
    }
}
