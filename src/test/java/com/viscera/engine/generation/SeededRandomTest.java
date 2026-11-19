package com.viscera.engine.generation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeededRandomTest {

    @Test
    @DisplayName("Should produce deterministic sequences with identical seed")
    void testDeterminism() {
        long seed = 123456789L;
        SeededRandom rng1 = new SeededRandom(seed);
        SeededRandom rng2 = new SeededRandom(seed);

        for (int i = 0; i < 50; i++) {
            assertEquals(rng1.nextInt(100), rng2.nextInt(100));
            assertEquals(rng1.nextFloat(), rng2.nextFloat());
            assertEquals(rng1.nextBoolean(), rng2.nextBoolean());
        }
    }

    @Test
    @DisplayName("Should generate integers strictly within specified bounds")
    void testBounds() {
        SeededRandom rng = new SeededRandom(42L);

        for (int i = 0; i < 100; i++) {
            int val = rng.nextInt(10);
            assertTrue(val >= 0 && val < 10);

            int ranged = rng.nextInt(5, 15);
            assertTrue(ranged >= 5 && ranged < 15);
        }
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException on invalid bounds")
    void testInvalidBounds() {
        SeededRandom rng = new SeededRandom(42L);

        assertThrows(IllegalArgumentException.class, () -> rng.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> rng.nextInt(-5));
        assertThrows(IllegalArgumentException.class, () -> rng.nextInt(10, 5));
    }

    @Test
    @DisplayName("Should reset sequence upon reseed")
    void testReseed() {
        long seed = 99999L;
        SeededRandom rng = new SeededRandom(seed);

        int first = rng.nextInt(1000);
        int second = rng.nextInt(1000);

        rng.reseed(seed);
        assertEquals(first, rng.nextInt(1000));
        assertEquals(second, rng.nextInt(1000));
    }
}
