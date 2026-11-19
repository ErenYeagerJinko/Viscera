package com.viscera.engine.belief;

import com.viscera.engine.model.Host;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Validates subjective belief tiles against authoritative ground truth.
 * When a discrepancy (lie) is discovered:
 * - The belief tile is marked as verified and reconciled with the actual tile type.
 * - The host's caught lies counter is incremented (unlocking ejection at >= 2).
 * - Run-level trust and scoring statistics are updated.
 */
public class LieDetector implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public LieDetector() {
    }

    /**
     * Verifies a belief tile against ground truth without external state mutation.
     *
     * @param actualTile   authoritative ground truth tile
     * @param believedTile subjective belief tile
     * @return true if a lie was exposed (actual != believed), false if truthful
     */
    public boolean verifyTile(Tile actualTile, BeliefTile believedTile) {
        if (actualTile == null || believedTile == null) {
            return false;
        }

        believedTile.setVerified(true);
        actualTile.setVerified(true);

        boolean lieExposed = actualTile.getActualType() != believedTile.getBelievedType();
        if (lieExposed) {
            believedTile.setLie(true);
            // Reconcile perception with ground truth
            believedTile.setBelievedType(actualTile.getActualType());
            return true;
        }

        return false;
    }

    /**
     * Verifies a belief tile and updates host and run state counters when a lie is caught.
     *
     * @param actualTile   authoritative ground truth tile
     * @param believedTile subjective belief tile
     * @param host         active possessed host (may be null if hostless)
     * @param runState     active game run state (may be null)
     * @return true if a lie was caught, false otherwise
     */
    public boolean verifyTile(Tile actualTile, BeliefTile believedTile, Host host, RunState runState) {
        boolean lieCaught = verifyTile(actualTile, believedTile);

        if (lieCaught) {
            if (host != null) {
                host.incrementCaughtLies();
            }
            if (runState != null) {
                runState.incrementLiesCaught();
            }
        }

        return lieCaught;
    }
}
