package com.viscera.client.ui.screen;

import com.viscera.api.dto.EntityDto;
import com.viscera.api.dto.FloorDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerRunTest {

    private static EntityDto entity(String id, String type, int x, int y, int hp, int max) {
        EntityDto e = new EntityDto();
        e.setId(id);
        e.setType(type);
        e.setX(x);
        e.setY(y);
        e.setHp(hp);
        e.setMaxHp(max);
        return e;
    }

    private static RunResponse response(int turn, int trust, List<String> log, EntityDto... entities) {
        List<TileDto> tiles = List.of(new TileDto(0, 0, "WALL", false, true), new TileDto(1, 0, "FLOOR", true, false),
                new TileDto(2, 0, "EXIT_DOOR", false, true), new TileDto(3, 0, "EMPTY", false, false));
        RunResponse r = new RunResponse("r1", 1, 0, 0f, trust, turn, new FloorDto(4, 3, tiles), List.of(entities),
                new ArrayList<>(log), false, false);
        // like the server: name the host the parasite is in, if there is one
        for (EntityDto e : entities) {
            if (e.getId().startsWith("host_")) {
                r.setPossessedHostId(e.getId());
            }
        }
        return r;
    }

    @Test
    void afterEjectTheEmptyHostOnTheSameTileIsNotThePlayer() {
        RunResponse r = response(0, 100, List.of(),
                entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 20, 30));
        r.setPossessedHostId(null);
        ServerRun run = ServerRun.ofResponse(r);

        assertTrue(run.hostless());
        assertEquals("Parasite (hostless)", run.hostName());
    }

    @Test
    void serverLieCounterShowsTheLieBannerEvenWithoutATrustDrop() {
        EntityDto[] cast = {entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 30, 30)};
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of(), cast));
        RunResponse next = response(1, 100, List.of(), cast);
        next.setLiesCaught(1);

        assertTrue(run.accept(next).lieCaught());
        assertEquals(1, run.lies());
    }

    @Test
    void mapsTilesToCells() {
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of("Run initiated.")));

        List<Cell> cells = run.beliefCells();

        assertEquals(3, cells.size(), "EMPTY tiles stay black");
        assertEquals(Terrain.WALL, cells.get(0).terrain());
        assertTrue(cells.get(1).believed(), "shimmering tiles are drawn as beliefs");
        assertEquals(Terrain.EXIT, cells.get(2).terrain());
        assertEquals(4, run.width());
    }

    @Test
    void playerIsTheHostTheParasiteIsIn() {
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of(),
                entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 29, 30),
                entity("e1", "Crawler", 2, 1, 10, 10)));

        assertEquals("Guard", run.hostName());
        assertEquals(29, run.life());
        assertFalse(run.hostless());
        List<RunView.ActorState> actors = run.actors();
        assertEquals(GameArt.GUARD, actors.get(0).art());
        assertTrue(actors.stream().noneMatch(a -> a.art() == GameArt.PARASITE), "parasite hidden inside the host");
        assertEquals("Crawler", run.enemyName());
        assertEquals(1, run.inputContext().enemies().size());
    }

    @Test
    void parasiteAloneIsHostless() {
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of(), entity("parasite_r1", "Parasite", 1, 1, 4, 5)));

        assertTrue(run.hostless());
        assertEquals(0, run.inputContext().attackRange());
        assertNull(run.abilityName());
    }

    @Test
    void trustDropIsACaughtLieAndOnlyNewLogLinesAreReturned() {
        EntityDto host = entity("host_r1", "Guard", 1, 1, 30, 30);
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of("Run initiated."),
                entity("parasite_r1", "Parasite", 1, 1, 5, 5), host));

        RunView.Outcome outcome = run.accept(response(1, 90, List.of("Run initiated.", "Player waited a turn."),
                entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 29, 30)));

        assertTrue(outcome.lieCaught());
        assertTrue(outcome.turnTaken());
        assertEquals(List.of("You wait."), outcome.messages(), "only the new line, in the player's words");
        assertEquals(1, run.lies());
        assertFalse(outcome.playerHit(), "losing 1 life is just the Guard's drain");
    }

    @Test
    void bigLifeDropIsAHitAndEnemyDamageIsSeen() {
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of(),
                entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 30, 30),
                entity("e1", "Crawler", 2, 1, 10, 10)));

        RunView.Outcome outcome = run.accept(response(1, 100, List.of(),
                entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 26, 30),
                entity("e1", "Crawler", 2, 1, 5, 10)));

        assertTrue(outcome.playerHit());
        assertTrue(outcome.crawlerHit());
    }

    @Test
    void movesSlideOneTileOnly() {
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of(),
                entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 30, 30)));

        run.accept(response(1, 100, List.of(),
                entity("parasite_r1", "Parasite", 2, 1, 5, 5), entity("host_r1", "Guard", 2, 1, 29, 30)));

        RunView.ActorState player = run.actors().get(0);
        assertTrue(player.moved());
        assertEquals(1, player.fromX());
    }

    @Test
    void unknownValuesAreReportedAsUnknown() {
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of()));

        assertEquals(0, run.par());
        assertEquals(-1, run.recalls());
        assertNull(run.trueCells());
    }

    @Test
    void terrainNames() {
        assertEquals(Terrain.SPIKES, ServerRun.terrain("SPIKE"));
        assertEquals(Terrain.SPIKES, ServerRun.terrain("spikes"));
        assertEquals(Terrain.EXIT, ServerRun.terrain("EXIT"));
        assertNull(ServerRun.terrain("EMPTY"));
        assertNull(ServerRun.terrain(null));
    }

    private static RunResponse view(String possessed, EntityDto... entities) {
        RunResponse r = response(1, 100, List.of(), entities);
        r.setPossessedHostId(possessed);
        return r;
    }

    @Test
    void anEmptyHostBodyIsDrawnAsVacantAndThePlayersHostIsNot() {
        ServerRun run = ServerRun.ofResponse(view("host_me", entity("parasite_r1", "Parasite", 1, 1, 5, 5),
                entity("host_me", "Guard", 1, 1, 30, 30), entity("host_f1_s0_0_12", "Bat", 3, 1, 18, 18),
                entity("enemy_1", "Crawler", 2, 2, 10, 10)));

        List<RunView.ActorState> actors = run.actors();

        assertFalse(actors.get(0).vacant(), "the player's own host");
        assertTrue(actors.stream().anyMatch(a -> a.art() == GameArt.BAT && a.vacant()), "the spare Bat");
        assertTrue(actors.stream().anyMatch(a -> a.art() == GameArt.CRAWLER && !a.vacant()), "enemies are never vacant");
    }

    @Test
    void theTelegraphIsTheTileTheServerSaysWillBeHit() {
        EntityDto crawler = entity("enemy_1", "Crawler", 3, 1, 10, 10);
        crawler.setTelegraphed(true);
        crawler.setAttackX(3);
        crawler.setAttackY(2);
        ServerRun run = ServerRun.ofResponse(view("host_me", entity("parasite_r1", "Parasite", 1, 1, 5, 5),
                entity("host_me", "Guard", 1, 1, 30, 30), crawler));

        RunView.ActorState enemy = run.actors().stream().filter(a -> a.art() == GameArt.CRAWLER).findFirst().orElseThrow();

        assertEquals(3, enemy.targetX());
        assertEquals(2, enemy.targetY());
    }

    @Test
    void anAnnouncedStepIsTheTileTheEnemyWillWalkOnto() {
        EntityDto hunter = entity("enemy_1", "Hunter", 4, 1, 12, 12);
        hunter.setTelegraphed(true);
        hunter.setTelegraphType("MOVE");
        hunter.setNextX(3);
        hunter.setNextY(1);
        ServerRun run = ServerRun.ofResponse(view("host_me", entity("parasite_r1", "Parasite", 1, 1, 5, 5),
                entity("host_me", "Guard", 1, 1, 30, 30), hunter));

        RunView.ActorState enemy = run.actors().stream().filter(a -> a.art() == GameArt.HUNTER).findFirst().orElseThrow();

        assertEquals(3, enemy.nextX());
        assertEquals(1, enemy.nextY());
        assertEquals(-1, enemy.targetX(), "a step is not an attack");
    }

    @Test
    void aStepThatIsNotNextDoorOrComesWithAnAttackIsNotDrawn() {
        EntityDto far = entity("enemy_1", "Hunter", 6, 1, 12, 12);
        far.setNextX(4);
        far.setNextY(1);
        EntityDto striking = entity("enemy_2", "Crawler", 3, 3, 10, 10);
        striking.setAttackX(3);
        striking.setAttackY(2);
        striking.setNextX(3);
        striking.setNextY(2);
        ServerRun run = ServerRun.ofResponse(view("host_me", entity("parasite_r1", "Parasite", 1, 1, 5, 5),
                entity("host_me", "Guard", 1, 1, 30, 30), far, striking));

        for (RunView.ActorState a : run.actors()) {
            assertEquals(-1, a.nextX(), a.art() + " has no step marker");
        }
    }

    @Test
    void anEnemyWithoutAnAnnouncedAttackMarksNothing() {
        EntityDto crawler = entity("enemy_1", "Crawler", 2, 1, 10, 10); // right next to the player
        ServerRun run = ServerRun.ofResponse(view("host_me", entity("parasite_r1", "Parasite", 1, 1, 5, 5),
                entity("host_me", "Guard", 1, 1, 30, 30), crawler));

        RunView.ActorState enemy = run.actors().stream().filter(a -> a.art() == GameArt.CRAWLER).findFirst().orElseThrow();

        assertEquals(-1, enemy.targetX());
    }

    @Test
    void anEnemyWalkingOutOfSightIsNotAHit() {
        EntityDto me = entity("parasite_r1", "Parasite", 1, 1, 5, 5);
        EntityDto host = entity("host_me", "Guard", 1, 1, 30, 30);
        RunResponse before = view("host_me", me, host, entity("enemy_1", "Crawler", 6, 1, 10, 10));
        RunResponse after = view("host_me", me, host); // it stepped behind a wall

        assertFalse(ServerRun.enemyLostHp(before, after));
    }

    @Test
    void anEnemyLosingLifeOrDyingBesideThePlayerIsAHit() {
        EntityDto me = entity("parasite_r1", "Parasite", 1, 1, 5, 5);
        EntityDto host = entity("host_me", "Guard", 1, 1, 30, 30);
        RunResponse before = view("host_me", me, host, entity("enemy_1", "Crawler", 2, 1, 10, 10));

        assertTrue(ServerRun.enemyLostHp(before, view("host_me", me, host, entity("enemy_1", "Crawler", 2, 1, 4, 10))));
        assertTrue(ServerRun.enemyLostHp(before, view("host_me", me, host)), "killed, so it is gone");
    }

    @Test
    void floorLiesPreservedWhenFloorCompleted() {
        EntityDto[] cast = {entity("parasite_r1", "Parasite", 1, 1, 5, 5), entity("host_r1", "Guard", 1, 1, 30, 30)};
        ServerRun run = ServerRun.ofResponse(response(0, 100, List.of(), cast));
        RunResponse turn1 = response(1, 100, List.of(), cast);
        turn1.setLiesCaught(2);
        run.accept(turn1);
        assertEquals(2, run.floorLies());

        // Exit step: server signals floorComplete = true
        RunResponse exitTurn = response(2, 100, List.of(), cast);
        exitTurn.setFloorComplete(true);
        exitTurn.setLiesCaught(2);
        run.accept(exitTurn);
        assertEquals(2, run.floorLies(), "floorLies must be preserved on floor complete");
    }
}
