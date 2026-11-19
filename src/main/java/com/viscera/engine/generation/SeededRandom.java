package com.viscera.engine.generation;

import java.io.Serial;
import java.io.Serializable;
import java.util.Random;

/**
 * Deterministic pseudo-random number generator initialized with a 64-bit seed.
 * Guarantees reproducible procedural generation across runs sharing identical seeds.
 */
public class SeededRandom implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final long initialSeed;
    private Random random;

    public SeededRandom(long seed) {
        this.initialSeed = seed;
        this.random = new Random(seed);
    }

    public long getSeed() {
        return initialSeed;
    }

    public void reseed(long seed) {
        this.random = new Random(seed);
    }

    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive: " + bound);
        }
        return random.nextInt(bound);
    }

    public int nextInt(int origin, int bound) {
        if (origin >= bound) {
            throw new IllegalArgumentException("origin must be less than bound: " + origin + " >= " + bound);
        }
        return origin + random.nextInt(bound - origin);
    }

    public float nextFloat() {
        return random.nextFloat();
    }

    public double nextDouble() {
        return random.nextDouble();
    }

    public boolean nextBoolean() {
        return random.nextBoolean();
    }
}
