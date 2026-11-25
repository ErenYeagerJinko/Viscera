package com.viscera.client.ui.screen;

import com.viscera.api.dto.EntityDto;
import com.viscera.api.dto.FloorDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.screen.RunView.Effect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The one-off animations worked out from two views of the run. */
class TurnEffectsTest {

    private static EntityDto entity(String id, String type, int x, int y, int hp) {
        return new EntityDto(id, type, x, y, hp, hp);
    }

    private static RunResponse view(int floor, String possessed, EntityDto... entities) {
        RunResponse r = new RunResponse();
        r.setFloorNumber(floor);
        r.setFloor(new FloorDto(20, 20, List.of()));
        r.setVisibleEntities(List.of(entities));
        r.setPossessedHostId(possessed);
        return r;
    }

    private static final EntityDto PARASITE = entity("parasite_r1", "Parasite", 5, 5, 5);
    private static final EntityDto GUARD = entity("host_me", "Guard", 5, 5, 30);

    @Test
    void anEnemyKilledNextToTheHostPlaysItsDeath() {
        RunResponse before = view(1, "host_me", PARASITE, GUARD, entity("enemy_1", "Crawler", 6, 5, 4));
        RunResponse after = view(1, "host_me", PARASITE, GUARD);

        assertEquals(List.of(new Effect(GameArt.CRAWLER, "death", 6, 5)),
                ServerRun.effects(before, after, "MOVE", true, List.of("Attacked Crawler for 6 damage.")));
    }

    @Test
    void anEnemyThatWalkedOutOfSightDidNotDie() {
        RunResponse before = view(1, "host_me", PARASITE, GUARD, entity("enemy_1", "Hunter", 10, 5, 12));
        RunResponse after = view(1, "host_me", PARASITE, GUARD);

        assertTrue(ServerRun.effects(before, after, "MOVE", true, List.of("Moved to (5, 5).")).isEmpty());
    }

    @Test
    void aRangedKillIsTakenFromTheLog() {
        RunResponse before = view(1, "host_me", PARASITE, GUARD, entity("enemy_1", "Sentry", 8, 5, 3));
        RunResponse after = view(1, "host_me", PARASITE, GUARD);

        assertEquals(List.of(new Effect(GameArt.SENTRY, "death", 8, 5)),
                ServerRun.effects(before, after, "ATTACK", true, List.of("Sentry was defeated!")));
    }

    @Test
    void aHostThatDiesUnderTheParasitePlaysItsDeath() {
        RunResponse before = view(1, "host_me", PARASITE, GUARD);
        RunResponse after = view(1, null, PARASITE);

        assertEquals(List.of(new Effect(GameArt.GUARD, "death", 5, 5)),
                ServerRun.effects(before, after, "MOVE", true, List.of()));
    }

    @Test
    void leavingAHostThatStillStandsIsAnEjection() {
        RunResponse before = view(1, "host_me", PARASITE, GUARD);
        EntityDto out = entity("parasite_r1", "Parasite", 6, 5, 5);
        RunResponse after = view(1, null, out, GUARD);

        assertEquals(List.of(new Effect(GameArt.PARASITE, "eject", 6, 5)),
                ServerRun.effects(before, after, "EJECT", true, List.of()));
    }

    @Test
    void enteringAHostIsAPossession() {
        EntityDto bat = entity("host_bat", "Bat", 6, 5, 18);
        RunResponse before = view(1, null, PARASITE, bat);
        RunResponse after = view(1, "host_bat", entity("parasite_r1", "Parasite", 6, 5, 5), bat);

        assertEquals(List.of(new Effect(GameArt.PARASITE, "possess", 6, 5)),
                ServerRun.effects(before, after, "MOVE", true, List.of("Possessed Bat.")));
    }

    @Test
    void anAbilityThatTookATurnPlaysTheHostsStrip() {
        RunResponse before = view(1, "host_me", PARASITE, GUARD);
        RunResponse after = view(1, "host_me", PARASITE, GUARD);

        assertEquals(List.of(new Effect(GameArt.GUARD, "ability", 5, 5)),
                ServerRun.effects(before, after, "ABILITY", true, List.of()));
        assertTrue(ServerRun.effects(before, after, "ABILITY", false, List.of()).isEmpty(), "refused: on cooldown");
    }

    @Test
    void aNewFloorIsNotADeath() {
        RunResponse before = view(1, "host_me", PARASITE, GUARD, entity("enemy_1", "Crawler", 6, 5, 4));
        RunResponse after = view(2, "host_me", PARASITE, GUARD);

        assertTrue(ServerRun.effects(before, after, "MOVE", true, List.of("Crawler was defeated!")).isEmpty());
    }
}
