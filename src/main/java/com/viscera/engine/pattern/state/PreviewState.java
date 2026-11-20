package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import com.viscera.engine.turn.TurnEngine;

import java.io.Serial;

/**
 * Concrete state representing the initial memory preview window in a newly entered section.
 * Reveals the structural terrain layout and exit door while blocking player movement inputs.
 * Ticks down its duration (e.g., 5.0s, 4.0s, 3.0s, 2.0s) before transitioning to PlayerTurnState.
 */
public class PreviewState implements GameState {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATE_NAME = "PREVIEW";
    public static final float DEFAULT_DURATION_SECONDS = 5.0f;

    private float durationSeconds;
    private float timeRemainingSeconds;
    private boolean expired;

    public PreviewState() {
        this(DEFAULT_DURATION_SECONDS);
    }

    public PreviewState(float durationSeconds) {
        this.durationSeconds = Math.max(0.5f, durationSeconds);
        this.timeRemainingSeconds = this.durationSeconds;
        this.expired = false;
    }

    @Override
    public void enter(RunState state) {
        this.timeRemainingSeconds = this.durationSeconds;
        this.expired = false;
    }

    @Override
    public void update(RunState state, TurnEngine engine) {
        if (timeRemainingSeconds <= 0) {
            this.expired = true;
        }
    }

    @Override
    public void exit(RunState state) {
        this.expired = true;
    }

    /**
     * Ticks down the remaining preview time in seconds.
     *
     * @param deltaSeconds elapsed real-time delta in seconds
     */
    public void tick(float deltaSeconds) {
        if (deltaSeconds > 0 && timeRemainingSeconds > 0) {
            timeRemainingSeconds -= deltaSeconds;
            if (timeRemainingSeconds <= 0) {
                timeRemainingSeconds = 0;
                expired = true;
            }
        }
    }

    public float getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(float durationSeconds) {
        this.durationSeconds = Math.max(0.5f, durationSeconds);
    }

    public float getTimeRemainingSeconds() {
        return timeRemainingSeconds;
    }

    public boolean isExpired() {
        return expired;
    }

    @Override
    public String getStateName() {
        return STATE_NAME;
    }

    @Override
    public boolean acceptsPlayerInput() {
        // Player movement is strictly locked during memory preview
        return false;
    }
}
