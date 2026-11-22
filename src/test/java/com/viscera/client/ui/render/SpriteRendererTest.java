package com.viscera.client.ui.render;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpriteRendererTest {
    @Test
    void ordinaryStepInterpolatesAndReducedMotionSnaps() {
        var step = new SpriteRenderer.Step(5, 5, 0);
        assertEquals(1, step.remaining(-1, false));
        assertEquals(0.5, step.remaining(0.060, false), 0.000001);
        assertEquals(0, step.remaining(0.120, false));
        assertEquals(0, step.remaining(0, true));
    }

    @Test
    void aTeleportCannotBeDrawnAsAnOrdinaryStep() {
        var origin = new SpriteRenderer.Step(5, 5, 0);
        assertThrows(IllegalArgumentException.class, () ->
                new SpriteRenderer.Actor(GameArt.MEDIC, 6, 6, List.of(), Double.NEGATIVE_INFINITY, origin));
    }
    @Test
    void flashFadesAndEndsAfter150Milliseconds() {
        assertEquals(0, SpriteRenderer.hitOpacity(10, 9.9, false));
        assertEquals(1, SpriteRenderer.hitOpacity(10, 10, false));
        assertEquals(0.5, SpriteRenderer.hitOpacity(10, 10.075, false), 0.00001);
        assertEquals(0, SpriteRenderer.hitOpacity(10, 10.150, false));
    }

    @Test
    void reducedMotionHoldsAStaticCueForOneSecond() {
        assertEquals(1, SpriteRenderer.hitOpacity(10, 10, true));
        assertEquals(1, SpriteRenderer.hitOpacity(10, 10.999, true));
        assertEquals(0, SpriteRenderer.hitOpacity(10, 11, true));
        assertEquals(0, SpriteRenderer.hitOpacity(Double.NEGATIVE_INFINITY, 10, true));
    }
    @Test
    void crawlerPoseFollowsTheReportedTargets() {
        var targets = new ArrayList<SpriteRenderer.Target>();
        targets.add(new SpriteRenderer.Target(4, 3));
        var attacking = new SpriteRenderer.Actor(GameArt.CRAWLER, 5, 3, targets);
        targets.clear();
        assertEquals(GameArt.CRAWLER_TELEGRAPH, attacking.frame());
        assertEquals(GameArt.CRAWLER, new SpriteRenderer.Actor(GameArt.CRAWLER, 5, 3, targets).frame());
    }

    @Test
    void terrainCannotBeDrawnThroughTheActorLayer() {
        assertThrows(IllegalArgumentException.class,
                () -> new SpriteRenderer.Actor(GameArt.SPIKES, 0, 0, List.of()));
    }
}
