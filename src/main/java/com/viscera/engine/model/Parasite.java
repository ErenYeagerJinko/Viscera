package com.viscera.engine.model;

import java.io.Serial;

public class Parasite extends Entity {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_HOSTLESS_TURNS = 8;
    public static final int PARASITE_BASE_HP = 10;

    private int hostlessTurnsRemaining;
    private Host currentHost;
    private int swapsThisFloor;
    private int totalSwaps;
    private int possessionStrain;

    public Parasite(Position pos) {
        this("parasite", pos);
    }

    public Parasite(String id, Position pos) {
        super(id, "Parasite", pos, PARASITE_BASE_HP);
        this.hostlessTurnsRemaining = DEFAULT_HOSTLESS_TURNS;
        this.currentHost = null;
        this.swapsThisFloor = 0;
        this.totalSwaps = 0;
        this.possessionStrain = 0;
    }

    public boolean isHostless() {
        return currentHost == null;
    }

    public int getHostlessTurnsRemaining() {
        return hostlessTurnsRemaining;
    }

    public void decrementHostlessTurns() {
        if (hostlessTurnsRemaining > 0) {
            hostlessTurnsRemaining--;
        }
    }

    public void resetHostlessTimer() {
        this.hostlessTurnsRemaining = DEFAULT_HOSTLESS_TURNS;
    }

    public Host getCurrentHost() {
        return currentHost;
    }

    public void possess(Host host) {
        if (host == null) {
            return;
        }
        this.currentHost = host;
        this.position = host.getPosition();
        resetHostlessTimer();

        // Possession costs the new host a flat 1 HP strain
        int strainCost = 1;
        host.takeDamage(strainCost);
        this.possessionStrain += strainCost;
        this.swapsThisFloor++;
        this.totalSwaps++;
    }

    public Host eject() {
        Host previousHost = this.currentHost;
        this.currentHost = null;
        this.currentHp = this.maxHp;
        resetHostlessTimer();
        return previousHost;
    }

    public void nextFloor() {
        this.swapsThisFloor = 0;
    }

    public int getSwapsThisFloor() {
        return swapsThisFloor;
    }

    public int getTotalSwaps() {
        return totalSwaps;
    }

    public int getPossessionStrain() {
        return possessionStrain;
    }
}
