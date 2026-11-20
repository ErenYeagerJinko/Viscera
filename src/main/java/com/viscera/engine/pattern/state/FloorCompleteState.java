package com.viscera.engine.pattern.state;

import com.viscera.engine.model.Relic;
import com.viscera.engine.model.RunState;
import com.viscera.engine.turn.TurnEngine;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete state active upon reaching the floor exit door.
 * Freezes board simulation, calculates and awards floor score,
 * generates 3 candidate Relic rewards for player selection,
 * and handles transition into the subsequent floor depth.
 */
public class FloorCompleteState implements GameState {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATE_NAME = "FLOOR_COMPLETE";

    private final List<Relic> offeredRelics;
    private Relic chosenRelic;
    private int awardedScore;
    private boolean readyForNextFloor;

    public FloorCompleteState() {
        this.offeredRelics = new ArrayList<>();
        this.chosenRelic = null;
        this.awardedScore = 0;
        this.readyForNextFloor = false;
    }

    @Override
    public void enter(RunState state) {
        this.readyForNextFloor = false;
        if (state != null && awardedScore > 0) {
            state.addScore(awardedScore);
        }
    }

    @Override
    public void update(RunState state, TurnEngine engine) {
        // Board is frozen; awaits relic selection from UI
        if (chosenRelic != null) {
            this.readyForNextFloor = true;
        }
    }

    @Override
    public void exit(RunState state) {
        if (state != null) {
            state.nextFloor();
        }
    }

    public void setOfferedRelics(List<Relic> relics) {
        this.offeredRelics.clear();
        if (relics != null) {
            this.offeredRelics.addAll(relics);
        }
    }

    public List<Relic> getOfferedRelics() {
        return Collections.unmodifiableList(offeredRelics);
    }

    public void selectRelic(Relic relic) {
        if (relic != null && offeredRelics.contains(relic)) {
            this.chosenRelic = relic;
            this.readyForNextFloor = true;
        }
    }

    public Relic getChosenRelic() {
        return chosenRelic;
    }

    public int getAwardedScore() {
        return awardedScore;
    }

    public void setAwardedScore(int awardedScore) {
        this.awardedScore = Math.max(0, awardedScore);
    }

    public boolean isReadyForNextFloor() {
        return readyForNextFloor;
    }

    public void setReadyForNextFloor(boolean readyForNextFloor) {
        this.readyForNextFloor = readyForNextFloor;
    }

    @Override
    public String getStateName() {
        return STATE_NAME;
    }

    @Override
    public boolean acceptsPlayerInput() {
        // Normal board movements are blocked during relic selection
        return false;
    }
}
