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

    /**
     * One term of the floor score, for showing how the score was made.
     *
     * @param name   what it is, for example "life" or "lies"
     * @param detail how it was worked out, for example "24 × 2"
     * @param points what it adds; negative for a penalty
     */
    public record Part(String name, String detail, int points) {
    }

    /**
     * The floor score split into its terms: base, life, turns under par and lies. They add up
     * to {@link #floorScore} unless the lies would take the score below 0.
     *
     * @param hostLifeLeft life of the host when the floor was cleared
     * @param par          par for the floor
     * @param turns        turns taken
     * @param liesCaught   lies caught on the floor
     * @return the terms in order
     */
    public static java.util.List<Part> parts(int hostLifeLeft, int par, int turns, int liesCaught) {
        int life = Math.max(0, hostLifeLeft);
        int under = Math.max(0, par - turns);
        int lies = Math.max(0, liesCaught);
        return java.util.List.of(
                new Part("base", "", BASE),
                new Part("life", life + " × " + PER_LIFE, PER_LIFE * life),
                new Part("under par", under + " × " + PER_TURN_UNDER_PAR, PER_TURN_UNDER_PAR * under),
                new Part("lies", lies + " × " + PER_LIE, -PER_LIE * lies));
    }

    /**
     * A score counting up from 0 to its total, quickly at first and settling at the end.
     *
     * @param total   the final score
     * @param elapsed seconds since the count started
     * @param seconds how long the count takes
     * @return the number to show; the total once the time is up
     */
    public static long countUp(long total, double elapsed, double seconds) {
        if (seconds <= 0 || elapsed >= seconds) {
            return total;
        }
        double t = Math.max(0, elapsed) / seconds;
        double eased = 1 - Math.pow(1 - t, 3);
        return Math.round(total * eased);
    }
}
