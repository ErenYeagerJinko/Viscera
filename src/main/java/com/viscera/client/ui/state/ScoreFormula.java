package com.viscera.client.ui.state;

/**
 * The GDD floor score:
 * {@code 500 + 2 × hostLifeLeft + 3 × max(0, par − turns) − 15 × liesCaught}, never below 0.
 * Par is the shortest path times 1.4, rounded up.
 */
public final class ScoreFormula {

    /** Points every cleared floor starts with. */
    public static final int BASE = 500;
    /** Points per point of host life left. */
    public static final int PER_LIFE = 2;
    /** Points per turn under par. */
    public static final int PER_TURN_UNDER_PAR = 3;
    /** Points lost per caught lie. */
    public static final int PER_LIE = 15;
    /** Par is the shortest path times this, rounded up. */
    public static final double PAR_FACTOR = 1.4;

    private ScoreFormula() {
    }

    /**
     * Score for one floor.
     *
     * @param hostLifeLeft life of the host when the floor was cleared, 0 if hostless
     * @param par          par for the floor
     * @param turns        turns taken
     * @param liesCaught   lies caught on the floor
     * @return the score, at least 0
     */
    public static int floorScore(int hostLifeLeft, int par, int turns, int liesCaught) {
        int score = BASE + PER_LIFE * Math.max(0, hostLifeLeft)
                + PER_TURN_UNDER_PAR * Math.max(0, par - turns)
                - PER_LIE * Math.max(0, liesCaught);
        return Math.max(0, score);
    }

    /**
     * Par for a floor.
     *
     * @param shortestPath shortest walk from start to exit, in steps
     * @return par in turns
     */
    public static int par(int shortestPath) {
        // whole-number maths: in doubles 10 * 1.4 is 14.000000000000002, which would round up to 15
        return (shortestPath * 14 + 9) / 10;
    }
}
