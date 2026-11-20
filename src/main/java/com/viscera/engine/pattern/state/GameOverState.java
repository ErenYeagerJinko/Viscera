package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import com.viscera.engine.turn.TurnEngine;

import java.io.Serial;

/**
 * Terminal game state reached upon parasite death or final campaign victory.
 * Disables all gameplay inputs, finalizes cumulative run score,
 * deactivates the RunState session, and prepares run summary analytics for persistence.
 */
public class GameOverState implements GameState {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATE_NAME = "GAME_OVER";

    private String causeOfDeath;
    private int finalScore;
    private boolean victory;
    private boolean runSummaryReady;

    public GameOverState() {
        this("Parasite perished.", false);
    }

    public GameOverState(String causeOfDeath, boolean victory) {
        this.causeOfDeath = (causeOfDeath != null) ? causeOfDeath : "Run ended.";
        this.victory = victory;
        this.finalScore = 0;
        this.runSummaryReady = false;
    }

    @Override
    public void enter(RunState state) {
        if (state != null) {
            state.setActive(false);
            this.finalScore = state.getTotalScore();
        }
        this.runSummaryReady = true;
    }

    @Override
    public void update(RunState state, TurnEngine engine) {
        // Terminal state: simulation is halted
    }

    @Override
    public void exit(RunState state) {
        // Terminal state: session cannot transition forward
    }

    public String getCauseOfDeath() {
        return causeOfDeath;
    }

    public void setCauseOfDeath(String causeOfDeath) {
        this.causeOfDeath = causeOfDeath;
    }

    public int getFinalScore() {
        return finalScore;
    }

    public void setFinalScore(int finalScore) {
        this.finalScore = Math.max(0, finalScore);
    }

    public boolean isVictory() {
        return victory;
    }

    public void setVictory(boolean victory) {
        this.victory = victory;
    }

    public boolean isRunSummaryReady() {
        return runSummaryReady;
    }

    @Override
    public String getStateName() {
        return STATE_NAME;
    }

    @Override
    public boolean acceptsPlayerInput() {
        // Disables all movement and ability inputs upon game over
        return false;
    }
}
