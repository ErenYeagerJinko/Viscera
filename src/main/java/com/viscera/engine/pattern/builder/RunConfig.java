package com.viscera.engine.pattern.builder;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable configuration defining the operational parameters for a game run session.
 * Created using the fluent GoF Builder pattern (RunConfig.Builder) for deterministic
 * seeded procedural generation, challenge mutator loads, and player profile binding.
 */
public class RunConfig implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String DEFAULT_HOST_TYPE = "GUARD";
    public static final int DEFAULT_START_FLOOR = 1;
    public static final float DEFAULT_SCORE_MULTIPLIER = 1.0f;

    private final long seed;
    private final String playerId;
    private final String initialHostType;
    private final boolean guestMode;
    private final int startFloor;
    private final List<String> activeMutators;
    private final float scoreMultiplier;
    private final boolean fogOfWarEnabled;

    private RunConfig(Builder builder) {
        this.seed = builder.seed;
        this.playerId = builder.playerId;
        this.initialHostType = builder.initialHostType;
        this.guestMode = builder.guestMode;
        this.startFloor = builder.startFloor;
        this.activeMutators = Collections.unmodifiableList(new ArrayList<>(builder.activeMutators));
        this.scoreMultiplier = builder.scoreMultiplier;
        this.fogOfWarEnabled = builder.fogOfWarEnabled;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(long seed) {
        return new Builder(seed);
    }

    public static RunConfig standardRun(long seed) {
        return new Builder(seed).build();
    }

    public static RunConfig guestRun() {
        return new Builder().withGuestMode(true).build();
    }

    public long getSeed() {
        return seed;
    }

    public String getPlayerId() {
        return playerId;
    }

    public String getInitialHostType() {
        return initialHostType;
    }

    public boolean isGuestMode() {
        return guestMode;
    }

    public int getStartFloor() {
        return startFloor;
    }

    public List<String> getActiveMutators() {
        return activeMutators;
    }

    public float getScoreMultiplier() {
        return scoreMultiplier;
    }

    public boolean isFogOfWarEnabled() {
        return fogOfWarEnabled;
    }

    public boolean hasMutator(String mutator) {
        if (mutator == null) return false;
        return activeMutators.stream().anyMatch(m -> m.equalsIgnoreCase(mutator.trim()));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RunConfig runConfig = (RunConfig) o;
        return seed == runConfig.seed &&
                guestMode == runConfig.guestMode &&
                startFloor == runConfig.startFloor &&
                Float.compare(runConfig.scoreMultiplier, scoreMultiplier) == 0 &&
                fogOfWarEnabled == runConfig.fogOfWarEnabled &&
                Objects.equals(playerId, runConfig.playerId) &&
                Objects.equals(initialHostType, runConfig.initialHostType) &&
                Objects.equals(activeMutators, runConfig.activeMutators);
    }

    @Override
    public int hashCode() {
        return Objects.hash(seed, playerId, initialHostType, guestMode, startFloor, activeMutators, scoreMultiplier, fogOfWarEnabled);
    }

    @Override
    public String toString() {
        return "RunConfig{" +
                "seed=" + seed +
                ", player='" + playerId + '\'' +
                ", host='" + initialHostType + '\'' +
                ", guest=" + guestMode +
                ", floor=" + startFloor +
                ", mutators=" + activeMutators.size() +
                ", scoreMult=" + scoreMultiplier +
                '}';
    }

    /**
     * Fluent Builder for assembling customized RunConfig instances.
     */
    public static class Builder {
        private long seed;
        private String playerId;
        private String initialHostType;
        private boolean guestMode;
        private int startFloor;
        private final List<String> activeMutators;
        private float scoreMultiplier;
        private boolean fogOfWarEnabled;

        public Builder() {
            this(System.currentTimeMillis());
        }

        public Builder(long seed) {
            this.seed = seed;
            this.playerId = "guest";
            this.initialHostType = DEFAULT_HOST_TYPE;
            this.guestMode = false;
            this.startFloor = DEFAULT_START_FLOOR;
            this.activeMutators = new ArrayList<>();
            this.scoreMultiplier = DEFAULT_SCORE_MULTIPLIER;
            this.fogOfWarEnabled = true;
        }

        public Builder withSeed(long seed) {
            this.seed = seed;
            return this;
        }

        public Builder withPlayerId(String playerId) {
            this.playerId = (playerId != null) ? playerId : "guest";
            return this;
        }

        public Builder withInitialHostType(String initialHostType) {
            this.initialHostType = (initialHostType != null) ? initialHostType.trim().toUpperCase() : DEFAULT_HOST_TYPE;
            return this;
        }

        public Builder withGuestMode(boolean guestMode) {
            this.guestMode = guestMode;
            if (guestMode) {
                this.playerId = "guest";
            }
            return this;
        }

        public Builder withStartFloor(int startFloor) {
            this.startFloor = Math.max(1, startFloor);
            return this;
        }

        public Builder addMutator(String mutator) {
            if (mutator != null && !mutator.trim().isEmpty()) {
                String clean = mutator.trim().toUpperCase();
                if (!activeMutators.contains(clean)) {
                    activeMutators.add(clean);
                }
            }
            return this;
        }

        public Builder withMutators(List<String> mutators) {
            if (mutators != null) {
                for (String m : mutators) {
                    addMutator(m);
                }
            }
            return this;
        }

        public Builder withScoreMultiplier(float scoreMultiplier) {
            this.scoreMultiplier = Math.max(0.1f, scoreMultiplier);
            return this;
        }

        public Builder withFogOfWar(boolean fogOfWarEnabled) {
            this.fogOfWarEnabled = fogOfWarEnabled;
            return this;
        }

        public RunConfig build() {
            return new RunConfig(this);
        }
    }
}
