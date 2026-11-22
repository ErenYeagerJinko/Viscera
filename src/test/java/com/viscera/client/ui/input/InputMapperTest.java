package com.viscera.client.ui.input;

import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputMapperTest {

    private final KeyBindingConfig bindings = KeyBindingConfig.defaults();
    private final InputMapper mapper = new InputMapper(bindings);

    private static InputContext guardAt(int x, int y, TargetCandidate... enemies) {
        return new InputContext(x, y, 1, List.of(enemies), "SHOCKWAVE", false, 0);
    }

    private static InputContext scoutAt(int x, int y, TargetCandidate... enemies) {
        return new InputContext(x, y, 3, List.of(enemies), "PIERCING_SHOT", true, 3);
    }

    @Test
    void movementKeysGiveMoveIntents() {
        assertEquals(Optional.of(new PlayerIntent("MOVE", "UP", null, null, null)),
                mapper.fromKey(KeyCode.W, guardAt(5, 5)));
        assertEquals(Optional.of(new PlayerIntent("MOVE", "LEFT", null, null, null)),
                mapper.fromKey(KeyCode.LEFT, guardAt(5, 5)));
    }

    @Test
    void simpleActions() {
        assertEquals("SKIP", mapper.fromKey(KeyCode.SPACE, guardAt(1, 1)).orElseThrow().commandType());
        assertEquals("EJECT", mapper.fromKey(KeyCode.Q, guardAt(1, 1)).orElseThrow().commandType());
        assertEquals("RECALL", mapper.fromKey(KeyCode.R, guardAt(1, 1)).orElseThrow().commandType());
    }

    @Test
    void unboundKeyDoesNothing() {
        assertTrue(mapper.fromKey(KeyCode.Z, guardAt(1, 1)).isEmpty());
    }

    @Test
    void attackPicksAdjacentEnemyForMeleeHost() {
        InputContext context = guardAt(5, 5, new TargetCandidate("far", 9, 5), new TargetCandidate("near", 5, 6));

        assertEquals(Optional.of(PlayerIntent.attack(5, 6)), mapper.fromKey(KeyCode.F, context));
    }

    @Test
    void attackWithNothingInRangeDoesNothing() {
        assertTrue(mapper.fromKey(KeyCode.F, guardAt(5, 5, new TargetCandidate("c", 7, 5))).isEmpty());
    }

    @Test
    void scoutAttacksAtRangeThree() {
        InputContext context = scoutAt(2, 2, new TargetCandidate("c", 4, 3));

        assertEquals(Optional.of(PlayerIntent.attack(4, 3)), mapper.fromKey(KeyCode.F, context));
    }

    @Test
    void tiesAreBrokenById() {
        InputContext context = guardAt(5, 5, new TargetCandidate("b", 6, 5), new TargetCandidate("a", 4, 5));

        assertEquals(Optional.of(PlayerIntent.attack(4, 5)), mapper.fromKey(KeyCode.F, context));
    }

    @Test
    void hostlessCannotAttack() {
        InputContext context = new InputContext(5, 5, 0, List.of(new TargetCandidate("c", 5, 6)), null, false, 0);

        assertTrue(mapper.fromKey(KeyCode.F, context).isEmpty());
        assertTrue(mapper.fromKey(KeyCode.E, context).isEmpty(), "no ability while hostless");
    }

    @Test
    void untargetedAbility() {
        assertEquals(Optional.of(new PlayerIntent("ABILITY", null, null, null, "SHOCKWAVE")),
                mapper.fromKey(KeyCode.E, guardAt(1, 1)));
    }

    @Test
    void targetedAbilityNeedsATarget() {
        assertTrue(mapper.fromKey(KeyCode.E, scoutAt(1, 1)).isEmpty());
        assertEquals(Optional.of(new PlayerIntent("ABILITY", null, 1, 3, "PIERCING_SHOT")),
                mapper.fromKey(KeyCode.E, scoutAt(1, 1, new TargetCandidate("c", 1, 3))));
    }

    @Test
    void clickAdjacentTileMoves() {
        assertEquals(Optional.of(PlayerIntent.of(GameAction.MOVE_RIGHT)), mapper.fromTileClick(6, 5, guardAt(5, 5)));
        assertEquals(Optional.of(PlayerIntent.of(GameAction.MOVE_UP)), mapper.fromTileClick(5, 4, guardAt(5, 5)));
    }

    @Test
    void clickFarOrDiagonalTileDoesNothing() {
        assertTrue(mapper.fromTileClick(8, 5, guardAt(5, 5)).isEmpty());
        assertTrue(mapper.fromTileClick(6, 6, guardAt(5, 5)).isEmpty());
    }

    @Test
    void clickOwnTileSkips() {
        assertEquals(Optional.of(PlayerIntent.of(GameAction.SKIP)), mapper.fromTileClick(5, 5, guardAt(5, 5)));
    }

    @Test
    void clickEnemyAttacksOnlyInRange() {
        TargetCandidate crawler = new TargetCandidate("c", 6, 5);
        TargetCandidate sentry = new TargetCandidate("s", 8, 5);

        assertEquals(Optional.of(PlayerIntent.attack(6, 5)), mapper.fromTileClick(6, 5, guardAt(5, 5, crawler)));
        assertTrue(mapper.fromTileClick(8, 5, guardAt(5, 5, sentry)).isEmpty());
    }

    @Test
    void rebindingIsPickedUpImmediately() {
        bindings.rebind(GameAction.ATTACK, 0, KeyCode.J);
        InputContext context = guardAt(5, 5, new TargetCandidate("c", 5, 6));

        assertTrue(mapper.fromKey(KeyCode.F, context).isEmpty());
        assertEquals(Optional.of(PlayerIntent.attack(5, 6)), mapper.fromKey(KeyCode.J, context));
    }

    @Test
    void everyActionHasAMoveDirectionOnlyIfItMoves() {
        for (GameAction action : GameAction.values()) {
            assertEquals(action.commandType().equals("MOVE"), action.isMove(), action.name());
        }
    }
}
