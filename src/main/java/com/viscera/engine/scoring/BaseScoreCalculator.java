package com.viscera.engine.scoring;

import java.io.Serial;
import java.io.Serializable;

/**
 * Standard implementation of the ScoreCalculator following GDD §6 specifications:
 * Score = 500 (Base Floor Clear)
 *       + (2 * hostLifeRemaining)
 *       + (3 * max(0, parTurns - turnsTaken))
 *       - (15 * liesCaught)
 * The final score is bounded to a non-negative integer (minimum 0).
 */
public class BaseScoreCalculator implements ScoreCalculator, Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_FLOOR_BONUS = 500;
    public static final int HP_BONUS_MULTIPLIER = 2;
    public static final int PAR_BONUS_MULTIPLIER = 3;
    public static final int LIE_PENALTY_MULTIPLIER = 15;

    public BaseScoreCalculator() {
    }

    @Override
    public int calculateFloorScore(int hostLifeRemaining, int turnsTaken, int parTurns, int liesCaught) {
        int hpBonus = calculateHpBonus(hostLifeRemaining);
        int parBonus = calculateParEfficiencyBonus(turnsTaken, parTurns);
        int liePenalty = calculateLiePenalty(liesCaught);

        int totalScore = BASE_FLOOR_BONUS + hpBonus + parBonus - liePenalty;
        return Math.max(0, totalScore);
    }

    public int calculateHpBonus(int hostLifeRemaining) {
        return Math.max(0, hostLifeRemaining) * HP_BONUS_MULTIPLIER;
    }

    public int calculateParEfficiencyBonus(int turnsTaken, int parTurns) {
        int turnsUnderPar = Math.max(0, parTurns - turnsTaken);
        return turnsUnderPar * PAR_BONUS_MULTIPLIER;
    }

    public int calculateLiePenalty(int liesCaught) {
        return Math.max(0, liesCaught) * LIE_PENALTY_MULTIPLIER;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        return o != null && getClass() == o.getClass();
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "BaseScoreCalculator{}";
    }
}
