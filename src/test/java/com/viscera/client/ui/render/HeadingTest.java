package com.viscera.client.ui.render;

import com.viscera.client.ui.render.SpriteRenderer.Actor;
import com.viscera.client.ui.render.SpriteRenderer.Target;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The next-step marker: a chevron on the tile an enemy will walk onto. */
class HeadingTest {

    @Test
    void theChevronPointsTheWayTheEnemyWalks() {
        double[] right = SpriteRenderer.chevron(0, 0, 1, 0, 10);
        assertTrue(right[0] > right[2] && right[0] > right[4], "the tip leads when walking right");
        assertEquals(right[3], -right[5], 1e-9, "the wings are mirrored");

        double[] up = SpriteRenderer.chevron(0, 0, 0, -1, 10);
        assertTrue(up[1] < up[3] && up[1] < up[5], "the tip leads when walking up");
    }

    @Test
    void theDirectionsLengthDoesNotChangeTheShape() {
        double[] unit = SpriteRenderer.chevron(5, 5, 0, 1, 12);
        double[] long_ = SpriteRenderer.chevron(5, 5, 0, 40, 12);
        for (int i = 0; i < unit.length; i++) {
            assertEquals(unit[i], long_[i], 1e-9);
        }
    }

    @Test
    void anAnnouncedStepMustBeNextDoor() {
        Actor hunter = new Actor(GameArt.HUNTER, 4, 4, List.of(), Double.NEGATIVE_INFINITY, null, false,
                new Target(4, 5));
        assertEquals(new Target(4, 5), hunter.next());
        assertNull(new Actor(GameArt.HUNTER, 4, 4, List.of()).next(), "no step unless one is announced");
        assertThrows(IllegalArgumentException.class, () -> new Actor(GameArt.HUNTER, 4, 4, List.of(),
                Double.NEGATIVE_INFINITY, null, false, new Target(6, 4)));
    }
}
