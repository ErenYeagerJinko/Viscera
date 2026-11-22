package com.viscera.client.ui.input;

import java.util.List;

/**
 * What the input mapper needs to know about the current turn to turn an
 * action into a command.
 *
 * @param playerX          player column
 * @param playerY          player row
 * @param attackRange      attack range of the current host in tiles, 0 while hostless
 * @param enemies          visible enemies
 * @param abilityId        ability the E key uses, or {@code null} if there is none ready
 * @param abilityTargeted  true when that ability needs a target tile
 * @param abilityRange     range of a targeted ability in tiles
 */
public record InputContext(
        int playerX,
        int playerY,
        int attackRange,
        List<TargetCandidate> enemies,
        String abilityId,
        boolean abilityTargeted,
        int abilityRange) {

    /**
     * Copies the enemy list so the record stays immutable.
     *
     * @param playerX         player column
     * @param playerY         player row
     * @param attackRange     attack range in tiles
     * @param enemies         visible enemies, {@code null} is treated as empty
     * @param abilityId       ability for the E key, or {@code null}
     * @param abilityTargeted whether the ability needs a target
     * @param abilityRange    range of a targeted ability
     */
    public InputContext {
        enemies = enemies == null ? List.of() : List.copyOf(enemies);
    }
}
