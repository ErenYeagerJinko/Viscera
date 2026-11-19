package com.viscera.engine.scoring;

/**
 * Strategy interface for calculating floor scores and run performance metrics.
 * Evaluates host health preservation, par turn efficiency, and cognitive lie penalties.
 */
public interface ScoreCalculator {

    /**
     * Computes the total score achieved on a completed floor based on performance metrics.
     *
     * @param hostLifeRemaining remaining hit points of the host at exit (0 if hostless)
     * @param turnsTaken        total turns elapsed on this floor
     * @param parTurns          target par turns computed for this floor layout
     * @param liesCaught        aggregate lies caught or unverified cognitive discrepancies
     * @return non-negative calculated score for the floor
     */
    int calculateFloorScore(int hostLifeRemaining, int turnsTaken, int parTurns, int liesCaught);
}
