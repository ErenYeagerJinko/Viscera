package com.viscera.client.ui.render;

import com.viscera.client.ui.render.CharacterFrames.Action;
import com.viscera.client.ui.render.SpriteRenderer.Actor;
import com.viscera.client.ui.render.SpriteRenderer.Step;
import com.viscera.client.ui.render.SpriteRenderer.Target;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class CharacterFramesTest {

    @Test
    void anEnemyWithMarkedTilesIsWindingUp() {
        Actor crawler = new Actor(GameArt.CRAWLER, 4, 4, List.of(new Target(5, 4)));

        assertEquals(Action.TELEGRAPH, CharacterFrames.action(crawler, 10, false));
        assertEquals(Action.TELEGRAPH, CharacterFrames.action(crawler, 10, true), "the threat shows even when still");
    }

    @Test
    void aStepPlaysTheWalkThenSettlesBackToIdle() {
        Actor guard = new Actor(GameArt.GUARD, 4, 4, List.of(), Double.NEGATIVE_INFINITY, new Step(3, 4, 10));

        assertEquals(Action.MOVE, CharacterFrames.action(guard, 10.1, false));
        assertEquals(Action.IDLE, CharacterFrames.action(guard, 10 + CharacterFrames.MOVE_SECONDS, false));
        assertEquals(Action.IDLE, CharacterFrames.action(guard, 10.1, true), "reduced motion has no walk cycle");
    }

    @Test
    void theWalkRunsThroughEveryFrameOnceAndHoldsTheLast() {
        double t = CharacterFrames.MOVE_SECONDS;

        assertEquals(0, CharacterFrames.frameIndex(Action.MOVE, 8, 0, false));
        assertEquals(4, CharacterFrames.frameIndex(Action.MOVE, 8, t / 2, false));
        assertEquals(7, CharacterFrames.frameIndex(Action.MOVE, 8, t * 2, false));
    }

    @Test
    void loopsWrapAroundAtTheirOwnSpeed() {
        assertEquals(0, CharacterFrames.frameIndex(Action.IDLE, 8, 0, false));
        assertEquals(1, CharacterFrames.frameIndex(Action.IDLE, 8, 1 / CharacterFrames.IDLE_FPS, false));
        assertEquals(0, CharacterFrames.frameIndex(Action.IDLE, 8, 8 / CharacterFrames.IDLE_FPS, false));
        assertEquals(3, CharacterFrames.frameIndex(Action.TELEGRAPH, 8, 3 / CharacterFrames.TELEGRAPH_FPS, false));
    }

    @Test
    void reducedMotionHoldsOneStillPose() {
        for (double t = 0; t < 3; t += 0.37) {
            assertEquals(0, CharacterFrames.frameIndex(Action.IDLE, 8, t, true));
            assertEquals(4, CharacterFrames.frameIndex(Action.TELEGRAPH, 9, t, true), "held mid wind-up");
        }
        assertEquals(0, CharacterFrames.frameIndex(Action.IDLE, 1, 5, false));
    }

    @Test
    void everyCharacterHasItsPackFolders() {
        assertEquals("hosts/guard/move", CharacterFrames.folder(GameArt.GUARD, Action.MOVE, 1, 0));
        assertEquals("enemies/crawler/move_attack", CharacterFrames.folder(GameArt.CRAWLER, Action.MOVE, 0, 1));
        assertEquals("enemies/warden/telegraph", CharacterFrames.folder(GameArt.WARDEN, Action.TELEGRAPH, 0, 0));
        assertNull(CharacterFrames.folder(GameArt.WARDEN, Action.MOVE, 1, 0), "the Warden keeps its idle");
        assertNull(CharacterFrames.folder(GameArt.SCOUT, Action.TELEGRAPH, 0, 0), "hosts don't telegraph");
        assertNull(CharacterFrames.folder(GameArt.FLOOR, Action.IDLE, 0, 0));
    }

    @Test
    void theParasiteWalksInTheDirectionOfTheStep() {
        assertEquals("parasite/move_right", CharacterFrames.folder(GameArt.PARASITE, Action.MOVE, 1, 0));
        assertEquals("parasite/move_left", CharacterFrames.folder(GameArt.PARASITE, Action.MOVE, -1, 0));
        assertEquals("parasite/move_up", CharacterFrames.folder(GameArt.PARASITE, Action.MOVE, 0, -1));
        assertEquals("parasite/move_down", CharacterFrames.folder(GameArt.PARASITE, Action.MOVE, 0, 1));
    }

    @Test
    void everyFolderNamedExistsInThePack() {
        // the art pack is shared outside git; this check runs where it is installed
        assumeTrue(getClass().getResource("/characters/hosts/guard/idle/idle_00.png") != null, "art pack not installed");
        for (GameArt art : List.of(GameArt.PARASITE, GameArt.GUARD, GameArt.BAT, GameArt.SCOUT, GameArt.MEDIC,
                GameArt.CRAWLER, GameArt.SENTRY, GameArt.BOMBER, GameArt.HUNTER, GameArt.WARDEN)) {
            for (Action action : Action.values()) {
                String folder = CharacterFrames.folder(art, action, 1, 0);
                if (folder != null) {
                    String name = folder.substring(folder.lastIndexOf('/') + 1);
                    assertNotNull(getClass().getResource("/characters/" + folder + "/" + name + "_00.png"), folder);
                }
            }
        }
    }

    @Test
    void theAnchorIgnoresFaintGlow() {
        // a 6x4 image: a solid 2x2 body at (2,1) and a faint glow pixel at (0,0)
        int[][] alpha = {
                {20, 0, 0, 0, 0, 0},
                {0, 0, 255, 255, 0, 0},
                {0, 0, 255, 200, 0, 0},
                {0, 0, 0, 0, 0, 0}};

        assertArrayEquals(new int[]{2, 1, 2, 2}, CharacterFrames.opaqueBounds(6, 4, (x, y) -> alpha[y][x]));
        assertNull(CharacterFrames.opaqueBounds(2, 2, (x, y) -> 0));
    }
}
