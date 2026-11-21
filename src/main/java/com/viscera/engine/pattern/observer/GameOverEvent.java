package com.viscera.engine.pattern.observer;

import java.io.Serial;
import java.util.Objects;

/**
 * Terminal event published when a run concludes, either through parasite death or campaign victory.
 * Provides complete run metrics for analytics, leaderboard updates, and summary persistence.
 */
public class GameOverEvent extends GameEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String EVENT_TYPE = "GAME_OVER";

    private final boolean victory;
    private final int finalScore;
    private final int floorsCleared;
    private final int totalTurns;
    private final int totalLiesCaught;
    private final String causeOfDeath;
    private final long seed;

    public GameOverEvent(boolean victory, int finalScore, int floorsCleared, int totalTurns,
                         int totalLiesCaught, String causeOfDeath, long seed) {
        super(EVENT_TYPE, buildDescription(victory, finalScore, causeOfDeath));
        this.victory = victory;
        this.finalScore = Math.max(0, finalScore);
        this.floorsCleared = Math.max(0, floorsCleared);
        this.totalTurns = Math.max(0, totalTurns);
        this.totalLiesCaught = Math.max(0, totalLiesCaught);
        this.causeOfDeath = (causeOfDeath != null) ? causeOfDeath : (victory ? "Campaign Victory" : "Parasite Perished");
        this.seed = seed;
    }

    public GameOverEvent(boolean victory, int finalScore, String causeOfDeath) {
        this(victory, finalScore, 0, 0, 0, causeOfDeath, 0L);
    }

    private static String buildDescription(boolean victory, int score, String reason) {
        return victory
                ? "VICTORY: Campaign successfully completed with final score: " + score
                : "GAME OVER: " + (reason != null ? reason : "Run terminated.") + " (Final score: " + score + ")";
    }

    public boolean isVictory() {
        return victory;
    }

    public int getFinalScore() {
        return finalScore;
    }

    public int getFloorsCleared() {
        return floorsCleared;
    }

    public int getTotalTurns() {
        return totalTurns;
    }

    public int getTotalLiesCaught() {
        return totalLiesCaught;
    }

    public String getCauseOfDeath() {
        return causeOfDeath;
    }

    public long getSeed() {
        return seed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        GameOverEvent that = (GameOverEvent) o;
        return victory == that.victory &&
                finalScore == that.finalScore &&
                floorsCleared == that.floorsCleared &&
                totalTurns == that.totalTurns &&
                totalLiesCaught == that.totalLiesCaught &&
                seed == that.seed &&
                Objects.equals(causeOfDeath, that.causeOfDeath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), victory, finalScore, floorsCleared, totalTurns, totalLiesCaught, causeOfDeath, seed);
    }

    @Override
    public String toString() {
        return "GameOverEvent{" +
                "victory=" + victory +
                ", score=" + finalScore +
                ", floors=" + floorsCleared +
                ", turns=" + totalTurns +
                ", lies=" + totalLiesCaught +
                ", reason='" + causeOfDeath + '\'' +
                ", seed=" + seed +
                '}';
    }
}
