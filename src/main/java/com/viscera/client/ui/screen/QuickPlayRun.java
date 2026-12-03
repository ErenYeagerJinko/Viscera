package com.viscera.client.ui.screen;

import com.viscera.client.ui.input.InputContext;
import com.viscera.client.ui.input.PlayerIntent;
import com.viscera.client.ui.input.TargetCandidate;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import com.viscera.client.ui.state.ScoreFormula;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A small local game behind Quick Play, so the game screen can be built and
 * played before it is connected to the server. It follows the GDD rules for
 * the parts the screen shows: belief vs verified tiles, lies, hazards,
 * telegraphed enemy attacks, abilities, recall, eject and possession.
 *
 * <p>It only uses client types, so swapping it for the real server later
 * doesn't touch the API contract.</p>
 */
final class QuickPlayRun implements RunView {

    // GDD values
    static final int MAX_TRUST = 100;
    static final int TRUST_PER_LIE = 10;
    static final int TRUST_PER_POSSESSION = 20;
    static final int LIES_TO_EJECT = 2;
    static final int HOSTLESS_TURNS = 8;
    static final int PARASITE_HP = 10;
    static final int RECALLS = 2;

    // placeholder values for the mock
    static final int CRAWLER_HP = 20;
    static final int CRAWLER_DAMAGE = 2;
    static final int CRAWLER_SIGHT = 6;
    static final int SPIKE_DAMAGE = 3;
    static final int VENT_DAMAGE = 2;
    static final int WATER_DAMAGE = 1;
    static final int MEND_HEAL = 8;
    static final int SHOCKWAVE_DAMAGE = 4;

    /** The two hosts in the mock and their GDD stats. */
    enum Host {
        GUARD("Guard", GameArt.GUARD, 60, 1, 5, "SHOCKWAVE", "Shockwave", 5),
        MEDIC("Medic", GameArt.MEDIC, 40, 2, 3, "MEND", "Mend", 6);

        final String label;
        final GameArt art;
        final int maxHp;
        final int drain;
        final int damage;
        final String abilityId;
        final String abilityName;
        final int cooldown;

        Host(String label, GameArt art, int maxHp, int drain, int damage, String abilityId, String abilityName,
             int cooldown) {
            this.label = label;
            this.art = art;
            this.maxHp = maxHp;
            this.drain = drain;
            this.damage = damage;
            this.abilityId = abilityId;
            this.abilityName = abilityName;
            this.cooldown = cooldown;
        }
    }


    private final char[][] map;
    private final Set<Long> verified = new HashSet<>();
    private final int par;

    private int px = QuickPlayFixture.GUARD_X - 1;
    private int py = QuickPlayFixture.GUARD_Y;
    private int prevPx = px;
    private int prevPy = py;
    private Host host = null;
    private int hostHp = 0;
    private int lies;
    private int floorLies;
    private int trust = MAX_TRUST;
    private int hostlessTurns = HOSTLESS_TURNS;
    private int parasiteHp = PARASITE_HP;
    private int cooldown;
    private int turn;
    private int recalls = RECALLS;

    private boolean crawlerAlive = true;
    private int cx = QuickPlayFixture.CRAWLER_X;
    private int cy = QuickPlayFixture.CRAWLER_Y;
    private int prevCx = cx;
    private int prevCy = cy;
    private int crawlerHp = CRAWLER_HP;
    private boolean crawlerTargetsPlayer;
    private int attackX = -1;
    private int attackY = -1;

    private boolean guardWaiting = true;
    private boolean medicWaiting = true;
    private boolean floorComplete;
    private boolean gameOver;

    private List<String> messages;
    private boolean terrainChanged;
    private boolean lieCaught;
    private boolean playerHit;
    private boolean crawlerHit;

    /**
     * Starts the run just after the opening preview.
     */
    QuickPlayRun() {
        map = new char[QuickPlayFixture.HEIGHT][QuickPlayFixture.WIDTH];
        for (char[] row : map) {
            java.util.Arrays.fill(row, ' ');
        }
        for (int r = 0; r < QuickPlayFixture.SECTION.length; r++) {
            String line = QuickPlayFixture.SECTION[r];
            for (int c = 0; c < line.length(); c++) {
                map[QuickPlayFixture.OFFSET_Y + r][QuickPlayFixture.OFFSET_X + c] = line.charAt(c);
            }
        }
        verified.add(key(px, py));
        par = ScoreFormula.par(shortestPathToExit());
        refreshTelegraph();
    }

    // -------------------------------------------------------------- input

    /**
     * Applies one player input.
     *
     * @param intent what the player wants to do
     * @return what happened
     */
    Outcome apply(PlayerIntent intent) {
        messages = new ArrayList<>();
        terrainChanged = false;
        lieCaught = false;
        playerHit = false;
        crawlerHit = false;
        prevPx = px;
        prevPy = py;
        prevCx = cx;
        prevCy = cy;
        if (gameOver || floorComplete) {
            messages.add(gameOver ? "The run is over." : "The floor is cleared.");
            return outcome(false, false);
        }
        boolean hostlessAtStart = host == null;
        boolean recall = false;
        boolean turnTaken = switch (intent.commandType()) {
            case "MOVE" -> move(intent.direction());
            case "SKIP" -> {
                Terrain standing = truth(px, py);
                int damage = switch (standing) {
                    case SPIKES -> SPIKE_DAMAGE;
                    case POISON_VENT -> VENT_DAMAGE;
                    case DEEP_WATER -> WATER_DAMAGE;
                    default -> 0;
                };
                if (damage > 0) {
                    messages.add(switch (standing) {
                        case SPIKES -> "Spikes! You take " + damage + " damage.";
                        case POISON_VENT -> "Poison gas! You take " + damage + " damage.";
                        default -> "Deep water drags at you. You take " + damage + " damage.";
                    });
                    damagePlayer(damage);
                }
                yield true;
            }
            case "ATTACK" -> attack(intent.targetX(), intent.targetY());
            case "ABILITY" -> ability();
            case "EJECT" -> eject();
            case "RECALL" -> {
                recall = recall();
                yield false; // recall doesn't use a turn
            }
            default -> {
                messages.add("That doesn't do anything here.");
                yield false;
            }
        };
        if (turnTaken) {
            endTurn(hostlessAtStart);
        }
        if (floorComplete && "MOVE".equals(intent.commandType())) {
            // scored after the turn ends, so the log matches the run summary
            messages.add("Floor cleared! Score " + floorScore() + ".");
        }
        return outcome(turnTaken, recall);
    }

    private boolean recall() {
        if (recalls == 0) {
            messages.add("No recalls left on this floor.");
            return false;
        }
        recalls--;
        messages.add("You recall the true layout of this section.");
        return true;
    }

    private boolean move(String direction) {
        int nx = px;
        int ny = py;
        switch (direction == null ? "" : direction) {
            case "UP" -> ny--;
            case "DOWN" -> ny++;
            case "LEFT" -> nx--;
            case "RIGHT" -> nx++;
            default -> {
                return false;
            }
        }
        if (crawlerAlive && nx == cx && ny == cy) {
            messages.add("The Crawler is in the way. Attack it instead.");
            return false;
        }
        if (guardWaiting && nx == QuickPlayFixture.GUARD_X && ny == QuickPlayFixture.GUARD_Y) {
            possessGuard(nx, ny);
            return true;
        }
        if (medicWaiting && nx == QuickPlayFixture.MEDIC_X && ny == QuickPlayFixture.MEDIC_Y) {
            possessMedic(nx, ny);
            return true;
        }
        char tile = symbol(nx, ny);
        if (tile == ' ') {
            messages.add("Your host doesn't know what is there.");
            return false;
        }
        if (tile == '#' || (tile == 'L' && verified.contains(key(nx, ny)))) {
            messages.add("A wall blocks the way.");
            return false;
        }
        if (tile == 'L') {
            catchLie(nx, ny);
            return true;
        }
        px = nx;
        py = ny;
        if (verified.add(key(nx, ny)) && (tile == 'b' || tile == '?')) {
            terrainChanged = true;
        }
        Terrain truth = truth(nx, ny);
        int damage = switch (truth) {
            case SPIKES -> SPIKE_DAMAGE;
            case POISON_VENT -> VENT_DAMAGE;
            case DEEP_WATER -> WATER_DAMAGE;
            default -> 0;
        };
        if (damage > 0) {
            messages.add(switch (truth) {
                case SPIKES -> "Spikes! You take " + damage + " damage.";
                case POISON_VENT -> "Poison gas! You take " + damage + " damage.";
                default -> "Deep water drags at you. You take " + damage + " damage.";
            });
            damagePlayer(damage);
        }
        if (truth == Terrain.EXIT) {
            floorComplete = true;
        }
        return true;
    }

    private boolean attack(Integer tx, Integer ty) {
        if (host == null) {
            messages.add("You need a host to attack.");
            return false;
        }
        if (!crawlerAlive || tx == null || ty == null || tx != cx || ty != cy) {
            messages.add("There's no enemy there.");
            return false;
        }
        int dist = Math.abs(tx - px) + Math.abs(ty - py);
        if (dist < 1 || dist > 3) {
            messages.add("That target is out of reach.");
            return false;
        }
        hitCrawler(host.damage);
        return true;
    }

    private boolean ability() {
        if (host == null) {
            messages.add("You need a host to use abilities.");
            return false;
        }
        if (cooldown > 0) {
            messages.add(host.abilityName + " is ready in " + cooldown + " moves.");
            return false;
        }
        if (host == Host.MEDIC) {
            int healed = Math.min(MEND_HEAL, host.maxHp - hostHp);
            hostHp += healed;
            messages.add("Mend heals your host for " + healed + ".");
        } else {
            messages.add("Shockwave!");
            if (crawlerAlive && Math.abs(cx - px) <= 1 && Math.abs(cy - py) <= 1) {
                hitCrawler(SHOCKWAVE_DAMAGE);
            }
        }
        cooldown = host.cooldown + 1; // endTurn takes one off straight away, the use itself doesn't count
        return true;
    }

    private boolean eject() {
        if (host == null) {
            messages.add("You have no host to leave.");
            return false;
        }
        if (lies < LIES_TO_EJECT) {
            messages.add("You can't eject yet. Catch " + (LIES_TO_EJECT - lies) + " more lie(s) first.");
            return false;
        }
        messages.add("You leave the " + host.label + ". Find a new host within " + HOSTLESS_TURNS + " turns.");
        loseHost();
        return true;
    }

    // -------------------------------------------------------------- rules

    private void endTurn(boolean hostlessAtStart) {
        turn++;
        if (cooldown > 0) {
            cooldown--;
        }
        if (host != null) {
            hostHp -= host.drain;
            if (hostHp <= 0) {
                messages.add("Your " + host.label + " has given out.");
                loseHost();
            }
        } else if (hostlessAtStart && !gameOver) {
            // only turns spent fully hostless count down
            hostlessTurns--;
            if (hostlessTurns == 0) {
                endRun("Without a host you wither away.");
            }
        }
        if (!gameOver && !floorComplete) {
            crawlerTurn();
        }
        refreshTelegraph();
    }

    private void crawlerTurn() {
        if (!crawlerAlive) {
            return;
        }
        if (crawlerTargetsPlayer && px == attackX && py == attackY) {
            messages.add("The Crawler bites you for " + CRAWLER_DAMAGE + ".");
            damagePlayer(CRAWLER_DAMAGE);
            return;
        }
        int dist = Math.abs(cx - px) + Math.abs(cy - py);
        if (dist > 1 && dist <= CRAWLER_SIGHT) {
            int[][] steps = {{Integer.signum(px - cx), 0}, {0, Integer.signum(py - cy)}};
            for (int[] s : steps) {
                int nx = cx + s[0];
                int ny = cy + s[1];
                if ((s[0] != 0 || s[1] != 0) && walkable(nx, ny) && !(nx == px && ny == py)
                        && !(medicWaiting && nx == QuickPlayFixture.MEDIC_X && ny == QuickPlayFixture.MEDIC_Y)) {
                    cx = nx;
                    cy = ny;
                    break;
                }
            }
        }
    }

    private void refreshTelegraph() {
        crawlerTargetsPlayer = crawlerAlive && !gameOver && Math.abs(cx - px) + Math.abs(cy - py) == 1;
        // the telegraphed tile stays fixed until the Crawler acts, so stepping away dodges it
        attackX = crawlerTargetsPlayer ? px : -1;
        attackY = crawlerTargetsPlayer ? py : -1;
    }

    private int targetX() {
        return attackX;
    }

    private int targetY() {
        return attackY;
    }

    private void catchLie(int x, int y) {
        verified.add(key(x, y));
        terrainChanged = true;
        lieCaught = true;
        lies++;
        floorLies++;
        trust = Math.max(0, trust - TRUST_PER_LIE);
        messages.add("Your host lied! That was a wall. (lies " + lies + "/" + LIES_TO_EJECT + ")");
        if (trust == 0 && host != null) {
            messages.add("Your host no longer trusts you and casts you out.");
            loseHost();
        }
    }

    void possessGuard(int x, int y) {
        guardWaiting = false;
        boolean sameHost = host == Host.GUARD;
        px = x;
        py = y;
        host = Host.GUARD;
        hostHp = sameHost ? Host.GUARD.maxHp - 1 : Host.GUARD.maxHp;
        lies = 0;
        cooldown = 0;
        hostlessTurns = 0;
        trust = Math.min(MAX_TRUST, trust + TRUST_PER_POSSESSION);
        verified.add(key(x, y));
        messages.add(sameHost
                ? "Transferred into another Guard! Health and abilities restored."
                : (host == null ? "You possess the Guard." : "Transformed into Guard!"));
    }

    void possessMedic(int x, int y) {
        medicWaiting = false;
        boolean sameHost = host == Host.MEDIC;
        px = x;
        py = y;
        host = Host.MEDIC;
        hostHp = sameHost ? Host.MEDIC.maxHp - 1 : Host.MEDIC.maxHp;
        lies = 0;
        cooldown = 0;
        hostlessTurns = 0;
        trust = Math.min(MAX_TRUST, trust + TRUST_PER_POSSESSION);
        verified.add(key(x, y));
        messages.add(sameHost
                ? "Transferred into another Medic! Health and abilities restored."
                : (host == null ? "You take over the Medic." : "Transformed into Medic! Find and use Mend to heal."));
    }

    void possessHostForTest(Host h) {
        this.host = h;
        this.hostHp = h.maxHp;
        this.hostlessTurns = 0;
        this.guardWaiting = false;
        this.px = QuickPlayFixture.GUARD_X;
        this.py = QuickPlayFixture.GUARD_Y;
        this.prevPx = px;
        this.prevPy = py;
        refreshTelegraph();
    }

    private void loseHost() {
        host = null;
        hostHp = 0;
        lies = 0;
        cooldown = 0;
        hostlessTurns = HOSTLESS_TURNS;
        parasiteHp = PARASITE_HP;
    }

    private void damagePlayer(int amount) {
        playerHit = true;
        if (host != null) {
            hostHp -= amount;
            if (hostHp <= 0) {
                messages.add("Your " + host.label + " has died.");
                loseHost();
            }
        } else {
            parasiteHp -= Math.min(2, amount);
            if (parasiteHp <= 0) {
                endRun("You were destroyed while hostless.");
            }
        }
    }

    private void hitCrawler(int damage) {
        crawlerHit = true;
        crawlerHp -= damage;
        messages.add("You hit the Crawler for " + damage + ".");
        if (crawlerHp <= 0) {
            crawlerAlive = false;
            messages.add("The Crawler is destroyed.");
        }
    }

    private void endRun(String message) {
        gameOver = true;
        messages.add(message);
    }

    private int floorScore() {
        return ScoreFormula.floorScore(host == null ? 0 : hostHp, par, turn, floorLies());
    }

    private int lieTotal() {
        int total = 0;
        for (long k : verified) {
            if (symbol((int) (k >> 16), (int) (k & 0xFFFF)) == 'L') {
                total++;
            }
        }
        return total;
    }

    private int shortestPathToExit() {
        int[][] dist = new int[QuickPlayFixture.HEIGHT][QuickPlayFixture.WIDTH];
        for (int[] row : dist) {
            java.util.Arrays.fill(row, -1);
        }
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{px, py});
        dist[py][px] = 0;
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            if (symbol(cur[0], cur[1]) == 'E') {
                return dist[cur[1]][cur[0]];
            }
            for (int[] s : steps) {
                int nx = cur[0] + s[0];
                int ny = cur[1] + s[1];
                if (walkable(nx, ny) && dist[ny][nx] < 0) {
                    dist[ny][nx] = dist[cur[1]][cur[0]] + 1;
                    queue.add(new int[]{nx, ny});
                }
            }
        }
        return 0;
    }

    // -------------------------------------------------------------- views

    /**
     * The tiles as the host sees them: verified tiles solid, the rest shimmering.
     *
     * @return visible cells
     */
    @Override
    public String floorTheme() {
        return "ruins";
    }

    @Override
    public List<Cell> beliefCells() {
        List<Cell> cells = new ArrayList<>();
        forEachKnown((x, y) -> {
            char tile = symbol(x, y);
            boolean known = verified.contains(key(x, y));
            boolean believed = (tile == 'b' || tile == 'L' || tile == '?') && !known;
            Terrain shown = believed ? (tile == '?' ? Terrain.CAUTION : Terrain.FLOOR) : truth(x, y);
            cells.add(new Cell(x, y, shown, believed));
        });
        return cells;
    }

    /**
     * The true terrain, shown during a recall. Hazards that haven't been
     * stepped on still show as caution markers.
     *
     * @return visible cells
     */
    @Override
    public List<Cell> trueCells() {
        List<Cell> cells = new ArrayList<>();
        forEachKnown((x, y) -> {
            Terrain t = truth(x, y);
            boolean hiddenHazard = symbol(x, y) == '?' && !verified.contains(key(x, y));
            cells.add(new Cell(x, y, hiddenHazard ? Terrain.CAUTION : t, false));
        });
        return cells;
    }

    /**
     * The characters to draw, player first.
     *
     * @return visible actors
     */
    @Override
    public List<ActorState> actors() {
        List<ActorState> list = new ArrayList<>();
        GameArt playerArt = host == null ? GameArt.PARASITE : host.art;
        list.add(new ActorState(playerArt, px, py, prevPx, prevPy, -1, -1, true));
        if (crawlerAlive) {
            list.add(new ActorState(GameArt.CRAWLER, cx, cy, prevCx, prevCy, targetX(), targetY(), false));
        }
        if (guardWaiting) {
            list.add(new ActorState(GameArt.GUARD, QuickPlayFixture.GUARD_X, QuickPlayFixture.GUARD_Y,
                    QuickPlayFixture.GUARD_X, QuickPlayFixture.GUARD_Y, -1, -1, false, true));
        }
        if (medicWaiting) {
            list.add(new ActorState(GameArt.MEDIC, QuickPlayFixture.MEDIC_X, QuickPlayFixture.MEDIC_Y,
                    QuickPlayFixture.MEDIC_X, QuickPlayFixture.MEDIC_Y, -1, -1, false, true));
        }
        return list;
    }

    /**
     * What the input mapper needs for this turn.
     *
     * @return the context
     */
    @Override
    public InputContext inputContext() {
        List<TargetCandidate> enemies = crawlerAlive ? List.of(new TargetCandidate("crawler", cx, cy)) : List.of();
        if (host == null) {
            return new InputContext(px, py, 0, enemies, null, false, 0);
        }
        return new InputContext(px, py, 3, enemies, cooldown == 0 ? host.abilityId : null, false, 0);
    }

    @Override
    public String hostName() {
        return host == null ? "Parasite (hostless)" : host.label;
    }

    @Override
    public int life() {
        return host == null ? Math.max(0, Math.min(hostlessTurns, parasiteHp)) : Math.max(0, hostHp);
    }

    @Override
    public int maxLife() {
        return host == null ? HOSTLESS_TURNS : host.maxHp;
    }

    @Override
    public boolean hostless() {
        return host == null;
    }

    @Override
    public int trust() {
        return trust;
    }

    @Override
    public int turn() {
        return turn;
    }

    @Override
    public int par() {
        return par;
    }

    @Override
    public int recalls() {
        return recalls;
    }

    @Override
    public int lies() {
        return lies;
    }

    @Override
    public boolean ejectUnlocked() {
        return host != null && lies >= LIES_TO_EJECT;
    }

    @Override
    public String abilityName() {
        return host == null ? null : host.abilityName;
    }

    @Override
    public int cooldown() {
        return cooldown;
    }

    int crawlerHp() {
        return crawlerAlive ? crawlerHp : 0;
    }

    @Override
    public int playerX() {
        return px;
    }

    @Override
    public int playerY() {
        return py;
    }

    @Override
    public boolean floorComplete() {
        return floorComplete;
    }

    /** Lies caught on this floor, across all hosts. */
    @Override
    public int floorLies() {
        return Math.max(floorLies, lieTotal());
    }

    /** Hosts possessed so far, in order. */
    @Override
    public List<String> hostsUsed() {
        List<String> list = new ArrayList<>();
        if (!guardWaiting) list.add(Host.GUARD.label);
        if (!medicWaiting) list.add(Host.MEDIC.label);
        if (list.isEmpty() && host != null) list.add(host.label);
        return list;
    }

    /** Host life when the floor was cleared, 0 while hostless. */
    @Override
    public int hostLifeLeft() {
        return host == null ? 0 : Math.max(0, hostHp);
    }

    @Override
    public boolean gameOver() {
        return gameOver;
    }

    // -------------------------------------------------------------- RunView

    @Override
    public java.util.concurrent.CompletableFuture<Outcome> play(PlayerIntent intent) {
        return java.util.concurrent.CompletableFuture.completedFuture(apply(intent));
    }

    @Override
    public float previewSeconds() {
        return 0f; // the practice floor starts just after its preview
    }

    @Override
    public java.util.concurrent.CompletableFuture<Outcome> refresh() {
        return java.util.concurrent.CompletableFuture.completedFuture(
                new Outcome(List.of(), false, false, false, false, false, false));
    }

    @Override
    public List<String> introMessages() {
        return List.of("Practice floor. You start as a hostless parasite.",
                "Step onto a host body to possess it.",
                "Section preview ended. Unverified terrain shimmers.");
    }

    @Override
    public int width() {
        return QuickPlayFixture.WIDTH;
    }

    @Override
    public int height() {
        return QuickPlayFixture.HEIGHT;
    }

    @Override
    public int floorNumber() {
        return 1;
    }

    @Override
    public int sectionIndex() {
        return 0;
    }

    @Override
    public int liesToEject() {
        return LIES_TO_EJECT;
    }

    @Override
    public String enemyName() {
        return crawlerAlive ? "Crawler" : null;
    }

    @Override
    public int enemyHp() {
        return crawlerHp();
    }

    @Override
    public int enemyMaxHp() {
        return CRAWLER_HP;
    }

    // -------------------------------------------------------------- test hooks

    /** Moves the player straight to a tile, for tests. */
    void place(int x, int y) {
        px = x;
        py = y;
        prevPx = x;
        prevPy = y;
        verified.add(key(x, y));
        refreshTelegraph();
    }

    /** Takes the Crawler out of the run, for tests that don't want it in the way. */
    void removeCrawler() {
        crawlerAlive = false;
        refreshTelegraph();
    }

    // -------------------------------------------------------------- helpers

    private Outcome outcome(boolean turnTaken, boolean recall) {
        return new Outcome(List.copyOf(messages), turnTaken, terrainChanged, lieCaught, playerHit, crawlerHit,
                recall);
    }

    private interface CellVisitor {
        void visit(int x, int y);
    }

    private void forEachKnown(CellVisitor visitor) {
        for (int y = 0; y < QuickPlayFixture.HEIGHT; y++) {
            for (int x = 0; x < QuickPlayFixture.WIDTH; x++) {
                if (map[y][x] != ' ') {
                    visitor.visit(x, y);
                }
            }
        }
    }

    private char symbol(int x, int y) {
        if (x < 0 || y < 0 || x >= QuickPlayFixture.WIDTH || y >= QuickPlayFixture.HEIGHT) {
            return ' ';
        }
        return map[y][x];
    }

    private Terrain truth(int x, int y) {
        return switch (symbol(x, y)) {
            case '#', 'L' -> Terrain.WALL;
            case 'E' -> Terrain.EXIT;
            case '^', '?' -> Terrain.SPIKES;
            case '~' -> Terrain.DEEP_WATER;
            case 'v' -> Terrain.POISON_VENT;
            default -> Terrain.FLOOR;
        };
    }

    private boolean walkable(int x, int y) {
        char tile = symbol(x, y);
        return tile != ' ' && tile != '#' && tile != 'L';
    }

    private static long key(int x, int y) {
        return ((long) x << 16) | y;
    }
}
