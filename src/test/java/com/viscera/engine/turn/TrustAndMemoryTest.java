package com.viscera.engine.turn;

import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.belief.BeliefTile;
import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RelicType;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lies, Trust and possession follow GDD 3.4, 3.5, D-05 and the relic table in 4.4. */
class TrustAndMemoryTest {

    private Floor floor;
    private GameBoard board;
    private RunState runState;
    private Parasite parasite;
    private TurnEngine engine;
    private BeliefMap memory;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        runState = new RunState(42L);
        parasite = new Parasite(new Position(1, 1));
        board.addEntity(parasite);
        engine = new TurnEngine(board, runState);
        memory = new BeliefMap();
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                memory.putBelief(new Position(x, y), new BeliefTile(new Position(x, y), TileType.FLOOR, false));
            }
        }
        engine.setBeliefMap(memory);
    }

    private void remember(int x, int y, TileType believed) {
        memory.putBelief(new Position(x, y), new BeliefTile(new Position(x, y), believed, true));
    }

    private GuardHost hostAt(String id, int x, int y) {
        GuardHost host = new GuardHost(id, new Position(x, y));
        board.addEntity(host);
        return host;
    }

    @Test
    @DisplayName("A caught lie costs 10 Trust")
    void aCaughtLieCostsTrust() {
        remember(3, 1, TileType.WALL); // a corridor remembered as a wall

        TurnResult result = engine.executeMove(Direction.RIGHT); // now next to it

        assertTrue(result.isLieCaught());
        assertEquals(90, runState.getTrustScore());
        assertEquals(1, runState.getTotalLiesCaught());
        assertTrue(memory.getBelief(new Position(3, 1)).isVerified());
        assertEquals(TileType.FLOOR, memory.getBelief(new Position(3, 1)).getBelievedType());
    }

    @Test
    @DisplayName("Lie Detector Optic halves the Trust lost per lie")
    void lieDetectorOpticHalvesTheLoss() {
        runState.addRelic(RelicType.LIE_DETECTOR_OPTIC);
        remember(3, 1, TileType.WALL);

        engine.executeMove(Direction.RIGHT);

        assertEquals(95, runState.getTrustScore());
    }

    @Test
    @DisplayName("A fresh host restores 20 Trust; going back into one doesn't")
    void onlyAFreshHostRestoresTrust() {
        // a host brings its own memory, which may hold lies; each costs 10 on top of the bonus
        runState.setTrustScore(20);
        hostAt("g1", 2, 1);

        int lies = runState.getTotalLiesCaught();
        engine.executeMove(Direction.RIGHT);
        assertEquals(20 + 20 - 10 * (runState.getTotalLiesCaught() - lies), runState.getTrustScore());

        hostAt("g2", 3, 1);
        int trust = runState.getTrustScore();
        lies = runState.getTotalLiesCaught();
        engine.executeMove(Direction.RIGHT); // into g2: fresh
        assertEquals(trust + 20 - 10 * (runState.getTotalLiesCaught() - lies), runState.getTrustScore());

        trust = runState.getTrustScore();
        lies = runState.getTotalLiesCaught();
        engine.executeMove(Direction.LEFT); // back into g1: not fresh
        assertEquals(trust - 10 * (runState.getTotalLiesCaught() - lies), runState.getTrustScore());
    }

    @Test
    @DisplayName("At Trust 0 a caught lie makes the host throw the parasite out")
    void trustZeroCastsTheParasiteOut() {
        GuardHost guard = hostAt("g1", 2, 1);
        engine.executeMove(Direction.RIGHT);
        assertSame(guard, parasite.getCurrentHost());
        runState.setTrustScore(10);
        // the host's own memory is shown now: put the false memory there
        engine.getBeliefMap().putBelief(new Position(4, 1), new BeliefTile(new Position(4, 1), TileType.WALL, true));

        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(parasite.isHostless());
        assertTrue(result.getMessage().contains("casts you out"), result.getMessage());
        assertTrue(guard.isAlive(), "the body stays behind");
    }

    @Test
    @DisplayName("Going back into a body keeps the damage it took: no free healing")
    void reenteringABodyKeepsItsDamage() {
        GuardHost first = hostAt("g1", 2, 1);
        engine.executeMove(Direction.RIGHT); // possess first
        first.takeDamage(15);
        int hpLeftBehind = first.getCurrentHp();
        hostAt("g2", 3, 1);
        engine.executeMove(Direction.RIGHT); // into the second

        engine.executeMove(Direction.LEFT); // back into the first

        assertSame(first, parasite.getCurrentHost());
        assertTrue(first.getCurrentHp() < hpLeftBehind, "strain and drain, never a refill: " + first.getCurrentHp());
    }

    @Test
    @DisplayName("Hazards are verified only by stepping on them (D-05)")
    void hazardsAreVerifiedOnlyOnContact() {
        floor.setTile(3, 1, new Tile(new Position(3, 1), TileType.SPIKES));
        remember(3, 1, TileType.FLOOR); // spikes remembered as floor

        engine.executeMove(Direction.RIGHT); // next to the spikes
        assertFalse(memory.getBelief(new Position(3, 1)).isVerified(), "seen from next door it still looks like floor");
        assertEquals(100, runState.getTrustScore());

        engine.executeMove(Direction.RIGHT); // onto the spikes
        assertTrue(memory.getBelief(new Position(3, 1)).isVerified());
        assertEquals(1, runState.getTotalLiesCaught());
    }

    @Test
    @DisplayName("A tile the host never remembered becomes known without counting as a lie")
    void unknownTilesAreNotLies() {
        BeliefMap partial = new BeliefMap();
        for (BeliefTile t : memory.getAllBeliefs()) {
            if (!t.getPosition().equals(new Position(3, 1))) {
                partial.putBelief(t.getPosition(), t);
            }
        }
        memory = partial;
        engine.setBeliefMap(memory);

        engine.executeMove(Direction.RIGHT);

        BeliefTile known = memory.getBelief(new Position(3, 1));
        assertNotNull(known);
        assertTrue(known.isVerified());
        assertEquals(0, runState.getTotalLiesCaught());
        assertEquals(100, runState.getTrustScore());
    }

    @Test
    @DisplayName("Sensory Web verifies one tile further away")
    void sensoryWebWidensVerification() {
        remember(3, 1, TileType.WALL);
        engine.executeWait();
        assertEquals(0, runState.getTotalLiesCaught(), "two tiles away is out of reach");

        runState.addRelic(RelicType.SENSORY_WEB);
        engine.executeWait();
        assertEquals(1, runState.getTotalLiesCaught());
    }

    @Test
    @DisplayName("Brace halves the damage a host takes for 2 turns")
    void braceHalvesDamage() {
        GuardHost guard = new GuardHost("g", new Position(5, 5));
        guard.brace(2);
        guard.takeDamage(6);
        assertEquals(GuardHost.BASE_HP - 3, guard.getCurrentHp());
        guard.tickBrace();
        guard.tickBrace();
        guard.takeDamage(6);
        assertEquals(GuardHost.BASE_HP - 9, guard.getCurrentHp());
    }

    @Test
    @DisplayName("Iron Plating takes 1 off every enemy hit")
    void ironPlatingSoftensHits() {
        GuardHost guard = hostAt("g1", 2, 1);
        engine.executeMove(Direction.RIGHT);
        board.addEntity(new CrawlerEnemy("c", new Position(3, 1)));
        int before = guard.getCurrentHp();
        runState.addRelic(RelicType.IRON_PLATING);

        engine.executeWait();

        int lost = before - guard.getCurrentHp();
        assertEquals(GuardHost.LIFE_DRAIN_PER_TURN + CrawlerEnemy.BASE_POWER - 1, lost);
    }

    @Test
    @DisplayName("Chrono Anchor gives one extra recall now and on every later floor")
    void chronoAnchorAddsARecall() {
        runState.addRelic(RelicType.CHRONO_ANCHOR);
        assertEquals(3, runState.getRecallsRemaining());
        runState.nextFloor();
        assertEquals(3, runState.getRecallsRemaining());
        runState.addRelic(RelicType.CHRONO_ANCHOR);
        assertEquals(3, runState.getRecallsRemaining(), "taking it twice changes nothing");
    }

    @Test
    @DisplayName("Each host shows its own memory, and verified tiles stay verified")
    void eachHostHasItsOwnMemory() {
        GuardHost a = hostAt("a", 2, 1);
        GuardHost b = hostAt("b", 8, 8);
        engine.beginFloor(a);
        BeliefMap ofA = engine.getBeliefMap();
        engine.executeMove(Direction.RIGHT); // into a: tiles around (2,1) get verified

        engine.showBeliefsOf(b);
        BeliefMap ofB = engine.getBeliefMap();
        assertFalse(ofA == ofB, "a different host remembers differently");
        assertTrue(ofB.getBelief(new Position(3, 1)).isVerified(), "a verified tile is a fact for every host");

        engine.showBeliefsOf(a);
        assertSame(ofA, engine.getBeliefMap(), "the same host always remembers the same");
        assertNull(null);
    }

    @Test
    @DisplayName("A body too weak for the jump dies, and the parasite is left without a host, not stuck")
    void aBodyKilledByStrainLeavesTheParasiteHostless() {
        GuardHost worn = hostAt("worn", 2, 1);
        worn.setCurrentHp(1); // possession strain is at least 1

        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(parasite.isHostless());
        assertFalse(worn.isAlive());
        assertTrue(result.getMessage().contains("too weak"), result.getMessage());
        assertEquals(Parasite.DEFAULT_HOSTLESS_TURNS - 1, parasite.getHostlessTurnsRemaining(), "the hostless clock runs");
    }
}
