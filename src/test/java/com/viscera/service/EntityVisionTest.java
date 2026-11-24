package com.viscera.service;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.EntityDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Anti-cheat for actors: only what the parasite can see is sent (GDD App. D.3, FR-S1). */
class EntityVisionTest {

    /** A 20x9 room of floor with a wall at (5, 4). */
    private static Floor room() {
        Floor floor = new Floor(1, 20, 9);
        for (int y = 0; y < 9; y++) {
            for (int x = 0; x < 20; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        floor.setTile(5, 4, new Tile(new Position(5, 4), TileType.WALL));
        return floor;
    }

    @Test
    void seesAcrossOpenGroundWithinSixTiles() {
        Floor floor = room();
        Position eye = new Position(2, 2);

        assertTrue(EntityVision.canSee(floor, eye, new Position(8, 2)), "6 tiles straight ahead");
        assertTrue(EntityVision.canSee(floor, eye, new Position(6, 6)), "a diagonal inside the radius");
        assertTrue(EntityVision.canSee(floor, eye, eye), "its own tile");
    }

    @Test
    void doesNotSeeBeyondTheRadius() {
        Floor floor = room();

        assertFalse(EntityVision.canSee(floor, new Position(2, 2), new Position(9, 2)), "7 tiles away");
        assertFalse(EntityVision.canSee(floor, new Position(0, 0), new Position(6, 6)), "a far diagonal");
    }

    @Test
    void wallsBlockTheView() {
        Floor floor = room();

        assertFalse(EntityVision.canSee(floor, new Position(3, 4), new Position(7, 4)), "the wall at (5,4) is between");
        assertTrue(EntityVision.canSee(floor, new Position(3, 4), new Position(5, 4)), "the wall itself can be seen");
        assertTrue(EntityVision.canSee(floor, new Position(3, 3), new Position(7, 3)), "a row above the wall is clear");
    }

    @Test
    void nothingIsSeenWithoutAnEye() {
        assertFalse(EntityVision.canSee(room(), null, new Position(1, 1)));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    void aRunNeverSendsActorsTheParasiteCannotSee() throws Exception {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        new DatabaseMigrator(ConnectionPool.getDataSource()).runMigrations();
        RunServiceImpl runs = new RunServiceImpl(new ProfileDaoJdbcImpl(ConnectionPool.getDataSource()),
                new RunDaoJdbcImpl(ConnectionPool.getDataSource()), new SaveGameDaoJdbcImpl(ConnectionPool.getDataSource()));

        for (long seed : new long[]{0x5EEDL, 42L, 777L}) {
            RunResponse view = runs.startNewRun(new CreateRunRequest(seed, null, "GUARD", true));
            String[] moves = {"RIGHT", "DOWN", "LEFT", "UP", "SKIP", "SKIP"};
            for (int turn = 0; turn <= moves.length && !view.isGameOver(); turn++) {
                EntityDto me = view.getVisibleEntities().stream()
                        .filter(e -> e.getId().startsWith("parasite_")).findFirst().orElseThrow();
                for (EntityDto e : view.getVisibleEntities()) {
                    int dx = e.getX() - me.getX();
                    int dy = e.getY() - me.getY();
                    boolean near = dx * dx + dy * dy <= EntityVision.RADIUS * EntityVision.RADIUS + EntityVision.RADIUS;
                    assertTrue(near || e.isTelegraphed(), "seed " + seed + ": " + e.getId() + " is out of sight");
                }
                if (turn < moves.length) {
                    view = runs.processCommand(view.getRunId(), moves[turn].equals("SKIP")
                            ? new CommandRequest("SKIP") : new CommandRequest("MOVE", moves[turn]));
                }
            }
        }
    }
}
