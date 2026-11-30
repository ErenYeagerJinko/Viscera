package com.viscera.client.ui.screen;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.EntityDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import com.viscera.client.ui.input.InputContext;
import com.viscera.client.ui.input.PlayerIntent;
import com.viscera.client.ui.input.TargetCandidate;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import com.viscera.client.api.ApiClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * A real run on the game server. Every input is sent as a command, and each
 * response is turned into what the screen draws: belief cells, sprites and
 * HUD values.
 *
 * <p>The server's response doesn't say directly when a lie was caught or the
 * player was hit, so this class works it out by comparing two responses:
 * trust falling means a caught lie (GDD: -10 per lie), and host life falling
 * by more than the turn's drain means a hit.</p>
 */
final class ServerRun implements RunView {

    /** Lies needed before eject unlocks (GDD). */
    static final int LIES_TO_EJECT = 2;

    private static final Set<String> ENEMIES = Set.of(
            "CRAWLER", "SENTRY", "BOMBER", "HUNTER", "LEECH", "SPITTER", "TANK", "WARDEN");
    private static final Set<String> HOSTS = Set.of(
            "GUARD", "BAT", "SCOUT", "MEDIC", "DIVER", "GHOST", "MINER");
    private static final Map<String, String> ABILITIES = Map.of(
            "GUARD", "Brace", "BAT", "Echo", "SCOUT", "Flare", "MEDIC", "Mend",
            "DIVER", "Hydro Blast", "GHOST", "Phase", "MINER", "Seismic Slam");
    private static final Map<String, Integer> DRAIN = Map.of(
            "GUARD", 1, "BAT", 1, "SCOUT", 1, "MEDIC", 2,
            "DIVER", 1, "GHOST", 1, "MINER", 1);

    private final ApiClient api;
    private RunResponse current;
    private RunResponse previous;
    private String lastCommand;
    private int logSeen;
    private int lies;
    private int floorLies;
    private int totalLies;
    private final Set<String> hostsUsed = new LinkedHashSet<>();

    private ServerRun(ApiClient api, RunResponse first) {
        this.api = api;
        this.current = first;
        this.logSeen = first.getEventLog() == null ? 0 : first.getEventLog().size();
        rememberHost();
        rememberEmptyHosts(first);
    }

    /**
     * Starts a run on the server.
     *
     * @param api      client for the server
     * @param seed     run seed
     * @param hostType starting host, for example {@code GUARD}
     * @param playerId server profile the run belongs to, or {@code null} for a guest run
     * @return completes on the JavaFX thread with the run
     */
    static CompletableFuture<ServerRun> start(ApiClient api, long seed, String hostType, String playerId) {
        return start(api, seed, hostType, playerId, false);
    }

    static CompletableFuture<ServerRun> start(ApiClient api, long seed, String hostType, String playerId,
                                              boolean seedRun) {
        return start(api, seed, hostType, playerId, seedRun, null);
    }

    static CompletableFuture<ServerRun> start(ApiClient api, long seed, String hostType, String playerId,
                                              boolean seedRun, String seedTheme) {
        CreateRunRequest req = new CreateRunRequest();
        req.setSeed(seed);
        req.setSelectedHostType(hostType);
        boolean guest = playerId == null || playerId.isBlank();
        req.setGuest(guest);
        req.setPlayerId(guest ? null : playerId);
        req.setSeedRun(seedRun);
        req.setSeedTheme(seedTheme);
        return api.startRun(req).thenApply(first -> new ServerRun(api, first));
    }

    /**
     * Resumes a profile's saved run on the server.
     *
     * @param api      client for the server
     * @param playerId server profile whose saved run to resume
     * @return completes with the run, under the new id the server gave it
     */
    static CompletableFuture<ServerRun> resume(ApiClient api, String playerId) {
        return api.resumeRun(playerId).thenApply(first -> new ServerRun(api, first));
    }

    /**
     * The seed the server generated this run from.
     *
     * @return the seed, 0 if the server didn't say
     */
    long seed() {
        return current.getSeed();
    }

    /**
     * Tells the server which relic was taken. The reply isn't shown: the view still holds the
     * next floor's preview, and the relic's effect shows in the next response anyway.
     *
     * @param relicId the relic, for example {@code IRON_PLATING}
     * @return completes when the server has it
     */
    CompletableFuture<Void> chooseRelic(String relicId) {
        return api.chooseRelic(current.getRunId(), relicId).thenAccept(r -> { });
    }

    /**
     * Saves this run on its profile and closes it on the server (save and quit).
     *
     * @return completes when the server has saved it
     */
    CompletableFuture<Void> save() {
        return api.saveRun(current.getRunId());
    }

    /** Saves a checkpoint without closing the active run on the server. */
    CompletableFuture<Void> saveCheckpoint() {
        return api.saveCheckpoint(current.getRunId());
    }

    @Override
    public CompletableFuture<Outcome> play(PlayerIntent intent) {
        CommandRequest cmd = new CommandRequest();
        String type = intent.commandType();
        lastCommand = type;
        cmd.setCommandType("SKIP".equals(type) ? "WAIT" : type);
        if (intent.direction() != null) {
            cmd.setDirection(intent.direction());
        }
        if (intent.targetX() != null && intent.targetY() != null) {
            cmd.setTargetX(intent.targetX());
            cmd.setTargetY(intent.targetY());
        }
        return api.sendCommand(current.getRunId(), cmd).thenApply(this::accept);
    }

    @Override
    public float previewSeconds() {
        return Math.max(0f, current.getPreviewTimeLeft());
    }

    @Override
    public CompletableFuture<Outcome> refresh() {
        lastCommand = null;
        return api.getState(current.getRunId()).thenApply(this::accept);
    }

    /** Takes in a new response and works out what changed since the last one. */
    Outcome accept(RunResponse next) {
        previous = current;
        current = next;
        List<String> log = next.getEventLog() == null ? List.of() : next.getEventLog();
        List<String> fresh = new ArrayList<>(log.subList(Math.min(logSeen, log.size()), log.size()));
        logSeen = log.size();

        boolean turnTaken = next.getTurnCount() > previous.getTurnCount();
        // a caught lie shows as the server's lie counter going up, or trust going down (GDD: -10 per lie)
        int newLies = Math.max(0, next.getLiesCaught() - previous.getLiesCaught());
        boolean lieCaught = newLies > 0 || next.getTrustScore() < previous.getTrustScore();
        if (lieCaught) {
            int added = Math.max(1, newLies);
            lies += added;
            floorLies += added;
            totalLies += added;
        }
        if (next.isFloorComplete()) {
            floorLies = Math.max(floorLies, Math.max(previous.getLiesCaught(), next.getLiesCaught()));
        }
        EntityDto before = playerEntity(previous);
        EntityDto after = playerEntity(next);
        boolean hostChanged = before == null || after == null || !before.getId().equals(after.getId());
        if (hostChanged) {
            lies = 0;
        }
        int drain = after == null ? 0 : DRAIN.getOrDefault(upper(after.getType()), 1);
        boolean playerHit = !hostChanged && after != null && before.getHp() - after.getHp() > drain;
        boolean enemyHit = enemyLostHp(previous, next);
        boolean terrainChanged = !sameTiles(previous, next);
        if (next.getFloorNumber() != previous.getFloorNumber() && !next.isFloorComplete()) {
            floorLies = 0;
        }
        rememberHost();
        rememberEmptyHosts(next);
        // the server sends the true map with previewTimeLeft > 0 for a section preview or a recall
        boolean trueMap = next.getPreviewTimeLeft() > 0;
        List<Effect> effects = effects(previous, next, lastCommand, turnTaken, fresh);
        // events are worked out from the server's own words; the log shows the player's version
        return new Outcome(LogText.friendly(fresh), turnTaken, terrainChanged || trueMap, lieCaught, playerHit,
                enemyHit, trueMap, effects, lifeChanges(previous, next, effects, fresh));
    }

    private static final java.util.regex.Pattern DAMAGE = java.util.regex.Pattern.compile("for (\\d+) damage");

    /**
     * The life changes to show as floating numbers. Enemies show every hit, a killed enemy shows
     * the blow that killed it (from the log when it says, else what it had left), and the
     * player's host shows hits and heals but not its ordinary drain, which would only be noise.
     *
     * @param previous the view before
     * @param next     the view after
     * @param effects  this turn's animations (to know which enemies died)
     * @param freshLog the log lines this turn added
     * @return the changes
     */
    static List<LifeChange> lifeChanges(RunResponse previous, RunResponse next, List<Effect> effects,
                                        List<String> freshLog) {
        List<LifeChange> list = new ArrayList<>();
        if (previous == null || next == null || previous.getFloorNumber() != next.getFloorNumber()) {
            return list;
        }
        Map<String, EntityDto> now = new HashMap<>();
        for (EntityDto e : next.getVisibleEntities()) {
            now.put(e.getId(), e);
        }
        int lastBlow = -1;
        for (String line : freshLog) {
            java.util.regex.Matcher m = DAMAGE.matcher(line);
            while (m.find()) {
                lastBlow = Integer.parseInt(m.group(1));
            }
        }
        for (EntityDto e : previous.getVisibleEntities()) {
            if (!isEnemy(e)) {
                continue;
            }
            EntityDto after = now.get(e.getId());
            if (after != null && after.getHp() < e.getHp()) {
                list.add(new LifeChange(after.getX(), after.getY(), after.getHp() - e.getHp(), false));
            } else if (after == null && effects.contains(new Effect(art(e), "death", e.getX(), e.getY()))) {
                int blow = lastBlow > 0 ? Math.min(lastBlow, Math.max(1, e.getHp())) : Math.max(1, e.getHp());
                list.add(new LifeChange(e.getX(), e.getY(), -blow, false));
            }
        }
        EntityDto before = playerEntity(previous);
        EntityDto after = playerEntity(next);
        if (before != null && after != null && before.getId().equals(after.getId())) {
            int drain = DRAIN.getOrDefault(upper(after.getType()), 1);
            int change = after.getHp() - before.getHp();
            if (change < -drain) {
                list.add(new LifeChange(after.getX(), after.getY(), change + drain, true));
            } else if (change > 0) {
                list.add(new LifeChange(after.getX(), after.getY(), change, true));
            }
        }
        return list;
    }

    /**
     * Works out this turn's one-off animations by comparing two views, since the server reports
     * events only as log text.
     * <ul>
     *   <li>an enemy that is gone and was in reach, or that the log says was defeated, died</li>
     *   <li>a host the parasite was in that is gone died</li>
     *   <li>a new {@code possessedHostId} is a possession</li>
     *   <li>leaving a host that is still standing is an ejection</li>
     *   <li>an ability command that took a turn played the host's ability</li>
     * </ul>
     *
     * @param previous   the view before
     * @param next       the view after
     * @param command    the command sent, or null for a plain refresh
     * @param turnTaken  whether the command used a turn
     * @param freshLog   the log lines this turn added
     * @return the animations, in the order they should start
     */
    static List<Effect> effects(RunResponse previous, RunResponse next, String command, boolean turnTaken,
                                List<String> freshLog) {
        List<Effect> list = new ArrayList<>();
        if (previous == null || next == null || previous.getFloorNumber() != next.getFloorNumber()) {
            return list; // a new floor: everything is new, nothing died
        }
        Map<String, EntityDto> now = new HashMap<>();
        for (EntityDto e : next.getVisibleEntities()) {
            now.put(e.getId(), e);
        }
        EntityDto before = playerEntity(previous);
        EntityDto after = playerEntity(next);
        boolean defeated = freshLog.stream().anyMatch(l -> l.toLowerCase(Locale.ROOT).contains("defeated"));
        for (EntityDto e : previous.getVisibleEntities()) {
            if (!isEnemy(e) || now.containsKey(e.getId()) || art(e) == null) {
                continue;
            }
            boolean inReach = near(e, before, 1) || near(e, after, 1);
            if (inReach || defeated && (near(e, before, 6) || near(e, after, 6))) {
                list.add(new Effect(art(e), "death", e.getX(), e.getY()));
            }
        }
        String wasIn = previous.getPossessedHostId();
        String isIn = next.getPossessedHostId();
        if (wasIn != null && !wasIn.equals(isIn)) {
            EntityDto oldHost = previous.getVisibleEntities().stream()
                    .filter(e -> e.getId().equals(wasIn)).findFirst().orElse(null);
            if (oldHost != null && art(oldHost) != null) {
                if (!now.containsKey(wasIn)) {
                    list.add(new Effect(art(oldHost), "death", oldHost.getX(), oldHost.getY()));
                } else if (isIn == null && after != null) {
                    list.add(new Effect(GameArt.PARASITE, "eject", after.getX(), after.getY()));
                }
            }
        }
        if (isIn != null && !isIn.equals(wasIn)) {
            EntityDto host = now.get(isIn);
            if (host != null) {
                list.add(new Effect(GameArt.PARASITE, "possess", host.getX(), host.getY()));
            }
        }
        if ("ABILITY".equals(command) && turnTaken && after != null && isIn != null && isIn.equals(wasIn)
                && art(after) != null && art(after) != GameArt.PARASITE) {
            list.add(new Effect(art(after), "ability", after.getX(), after.getY()));
        }
        for (EntityDto e : now.values()) {
            if ("ABILITY".equals(e.getState()) && art(e) != null && art(e) != GameArt.PARASITE
                    && (after == null || !e.getId().equals(after.getId()))) {
                list.add(new Effect(art(e), "ability", e.getX(), e.getY()));
            }
        }
        return list;
    }

    private static boolean near(EntityDto e, EntityDto eye, int reach) {
        if (eye == null) {
            return false;
        }
        int dx = e.getX() - eye.getX();
        int dy = e.getY() - eye.getY();
        return reach == 1 ? Math.abs(dx) + Math.abs(dy) <= 1 : dx * dx + dy * dy <= reach * reach + reach;
    }

    // -------------------------------------------------------------- map

    @Override
    public List<String> introMessages() {
        return current.getEventLog() == null ? List.of() : LogText.friendly(current.getEventLog());
    }

    @Override
    public int width() {
        return current.getFloor().getWidth();
    }

    @Override
    public int height() {
        return current.getFloor().getHeight();
    }

    @Override
    public String floorTheme() {
        String theme = current.getFloor() != null ? current.getFloor().getTheme() : null;
        return theme != null ? theme : "hospital";
    }

    @Override
    public int floorNumber() {
        return current.getFloorNumber();
    }

    @Override
    public int sectionIndex() {
        return current.getSectionIndex();
    }

    @Override
    public List<Cell> beliefCells() {
        List<Cell> cells = new ArrayList<>();
        for (TileDto t : current.getFloor().getTiles()) {
            Terrain terrain = terrain(t.getVisualType());
            if (terrain != null && t.getX() >= 0 && t.getY() >= 0 && t.getX() < width() && t.getY() < height()) {
                cells.add(new Cell(t.getX(), t.getY(), terrain, t.isShimmering()));
            }
        }
        return cells;
    }

    @Override
    public List<Cell> trueCells() {
        return null; // the server shows the true map through previews, not on request
    }

    static Terrain terrain(String visualType) {
        if (visualType == null) {
            return null;
        }
        return switch (upper(visualType)) {
            case "FLOOR" -> Terrain.FLOOR;
            case "WALL" -> Terrain.WALL;
            case "EXIT", "EXIT_DOOR" -> Terrain.EXIT;
            case "SPIKE", "SPIKES" -> Terrain.SPIKES;
            case "POISON_VENT" -> Terrain.POISON_VENT;
            case "DEEP_WATER" -> Terrain.DEEP_WATER;
            case "CAUTION" -> Terrain.CAUTION;
            default -> null; // EMPTY and anything unknown stays black
        };
    }

    @Override
    public List<ActorState> actors() {
        List<ActorState> list = new ArrayList<>();
        EntityDto player = playerEntity(current);
        Map<String, int[]> before = new HashMap<>();
        if (previous != null) {
            for (EntityDto e : previous.getVisibleEntities()) {
                before.put(e.getId(), new int[]{e.getX(), e.getY()});
            }
        }
        if (player != null) {
            list.add(actor(player, before, true));
        }
        for (EntityDto e : current.getVisibleEntities()) {
            if (player != null && e.getId().equals(player.getId())) {
                continue;
            }
            if (isParasite(e) && player != null && e.getX() == player.getX() && e.getY() == player.getY()) {
                continue; // the parasite is inside the host, so only the host is drawn
            }
            if (art(e) != null) {
                list.add(actor(e, before, false));
            }
        }
        return list;
    }

    private ActorState actor(EntityDto e, Map<String, int[]> before, boolean isPlayer) {
        int[] from = before.getOrDefault(e.getId(), new int[]{e.getX(), e.getY()});
        if (Math.abs(from[0] - e.getX()) + Math.abs(from[1] - e.getY()) != 1) {
            from = new int[]{e.getX(), e.getY()}; // only single steps slide; anything else jumps
        }
        // the server names the tile an enemy will strike next turn (its telegraph)
        int tx = !isPlayer && e.getAttackX() >= 0 ? e.getAttackX() : -1;
        int ty = tx >= 0 ? e.getAttackY() : -1;
        GameArt art = isPlayer && art(e) == null ? GameArt.PARASITE : art(e);
        boolean vacant = !isPlayer && !isParasite(e) && !hostKey(e).isEmpty();
        // and the tile it will walk onto, when it announces a step instead of an attack
        boolean steps = !isPlayer && tx < 0 && e.getNextX() >= 0
                && Math.abs(e.getNextX() - e.getX()) + Math.abs(e.getNextY() - e.getY()) == 1;
        int nx = steps ? e.getNextX() : -1;
        int ny = steps ? e.getNextY() : -1;
        return new ActorState(art, e.getX(), e.getY(), from[0], from[1], tx, ty, isPlayer, vacant, nx, ny);
    }

    static GameArt art(EntityDto e) {
        String type = upper(e.getType());
        if (type.startsWith("PARASITE")) {
            return GameArt.PARASITE;
        }
        for (String name : List.of("GUARD", "BAT", "SCOUT", "MEDIC", "DIVER", "GHOST", "MINER",
                "CRAWLER", "SENTRY", "BOMBER", "HUNTER", "LEECH", "SPITTER", "TANK", "WARDEN")) {
            if (type.contains(name)) {
                return GameArt.valueOf(name);
            }
        }
        return null;
    }

    // -------------------------------------------------------------- HUD

    @Override
    public InputContext inputContext() {
        EntityDto player = playerEntity(current);
        List<TargetCandidate> enemies = new ArrayList<>();
        for (EntityDto e : current.getVisibleEntities()) {
            if (isEnemy(e)) {
                enemies.add(new TargetCandidate(e.getId(), e.getX(), e.getY()));
            }
        }
        int x = player == null ? 0 : player.getX();
        int y = player == null ? 0 : player.getY();
        if (hostless()) {
            return new InputContext(x, y, 0, enemies, null, false, 0);
        }
        int range = "SCOUT".equals(hostType()) ? 3 : 1;
        return new InputContext(x, y, range, enemies, upper(abilityName()), false, 0);
    }

    @Override
    public String hostName() {
        return hostless() ? "Parasite (hostless)" : capitalise(hostType());
    }

    @Override
    public int life() {
        EntityDto p = playerEntity(current);
        return p == null ? 0 : Math.max(0, p.getHp());
    }

    @Override
    public int maxLife() {
        EntityDto p = playerEntity(current);
        return p == null ? 0 : p.getMaxHp();
    }

    @Override
    public boolean hostless() {
        EntityDto p = playerEntity(current);
        return p == null || isParasite(p);
    }

    @Override
    public int trust() {
        return current.getTrustScore();
    }

    @Override
    public int turn() {
        return current.getTurnCount();
    }

    @Override
    public int par() {
        return current.getParTurns();
    }

    @Override
    public int recalls() {
        return current.getRecallsRemaining();
    }

    @Override
    public int lies() {
        return lies;
    }

    @Override
    public int liesToEject() {
        return LIES_TO_EJECT;
    }

    @Override
    public boolean ejectUnlocked() {
        return !hostless() && lies >= LIES_TO_EJECT;
    }

    @Override
    public String abilityName() {
        return hostless() ? null : ABILITIES.get(hostType());
    }

    @Override
    public int cooldown() {
        return 0; // not in the server response yet
    }

    @Override
    public String enemyName() {
        EntityDto e = nearestEnemy();
        return e == null ? null : capitalise(upper(e.getType()));
    }

    @Override
    public int enemyHp() {
        EntityDto e = nearestEnemy();
        return e == null ? 0 : e.getHp();
    }

    @Override
    public int enemyMaxHp() {
        EntityDto e = nearestEnemy();
        return e == null ? 0 : e.getMaxHp();
    }

    @Override
    public int playerX() {
        EntityDto p = playerEntity(current);
        return p == null ? 0 : p.getX();
    }

    @Override
    public int playerY() {
        EntityDto p = playerEntity(current);
        return p == null ? 0 : p.getY();
    }

    @Override
    public boolean floorComplete() {
        return current.isFloorComplete();
    }

    @Override
    public boolean gameOver() {
        return current.isGameOver();
    }

    @Override
    public int hostLifeLeft() {
        return hostless() ? 0 : life();
    }

    @Override
    public int floorLies() {
        return Math.max(floorLies, current.getLiesCaught());
    }

    @Override
    public List<String> hostsUsed() {
        return List.copyOf(hostsUsed);
    }

    /** Builds a run from a first response without a server, for tests. */
    /** Empty hosts the player has seen on this floor, by id, at the tile they were last seen. */
    private final Map<String, int[]> hostsSeen = new java.util.LinkedHashMap<>();
    private int hostsFloor = -1;

    /**
     * Keeps track of the empty hosts the player has seen, so a hostless parasite knows where to
     * head. Only what was in sight is remembered: a host is forgotten when it is taken, when the
     * floor changes, or when its tile is in sight again and it isn't there.
     */
    private void rememberEmptyHosts(RunResponse view) {
        if (view == null || view.getVisibleEntities() == null) {
            return;
        }
        if (view.getFloorNumber() != hostsFloor) {
            hostsSeen.clear();
            hostsFloor = view.getFloorNumber();
        }
        EntityDto me = playerEntity(view);
        java.util.Set<String> inSight = new java.util.HashSet<>();
        for (EntityDto e : view.getVisibleEntities()) {
            inSight.add(e.getId());
            boolean empty = !isParasite(e) && !hostKey(e).isEmpty() && !e.getId().equals(view.getPossessedHostId())
                    && (me == null || !e.getId().equals(me.getId()));
            if (empty) {
                hostsSeen.put(e.getId(), new int[]{e.getX(), e.getY()});
            }
        }
        if (view.getPossessedHostId() != null) {
            hostsSeen.remove(view.getPossessedHostId());
        }
        if (me != null) {
            hostsSeen.entrySet().removeIf(h -> !inSight.contains(h.getKey())
                    && near(h.getValue()[0], h.getValue()[1], me.getX(), me.getY()));
        }
    }

    /** Within the parasite's sight radius (6 tiles, GDD). */
    private static boolean near(int x, int y, int fromX, int fromY) {
        int dx = x - fromX, dy = y - fromY;
        return dx * dx + dy * dy <= 6 * 6 + 6;
    }

    @Override
    public List<int[]> rememberedHosts() {
        return hostsSeen.values().stream().map(int[]::clone).toList();
    }

    @Override
    public LogText.Ending ending() {
        return LogText.ending(current.getEventLog() == null ? List.of() : current.getEventLog());
    }

    static ServerRun ofResponse(RunResponse first) {
        return new ServerRun(null, first);
    }

    /** Run id on the server. */
    String runId() {
        return current.getRunId();
    }

    // -------------------------------------------------------------- helpers

    /** The entity the player controls: the host the parasite is in, or the parasite while hostless. */
    static EntityDto playerEntity(RunResponse r) {
        if (r == null || r.getVisibleEntities() == null) {
            return null;
        }
        EntityDto parasite = null;
        for (EntityDto e : r.getVisibleEntities()) {
            if (isParasite(e)) {
                parasite = e;
            }
        }
        if (parasite == null) {
            return null;
        }
        // the server says which host the parasite is in; an empty host body can share its tile after an eject
        String hostId = r.getPossessedHostId();
        if (hostId == null) {
            return parasite;
        }
        for (EntityDto e : r.getVisibleEntities()) {
            if (hostId.equals(e.getId())) {
                return e;
            }
        }
        return parasite;
    }

    private static boolean isParasite(EntityDto e) {
        return upper(e.getType()).startsWith("PARASITE") || upper(e.getId()).startsWith("PARASITE");
    }

    private static boolean isEnemy(EntityDto e) {
        String type = upper(e.getType());
        return ENEMIES.stream().anyMatch(type::contains);
    }

    private static String hostKey(EntityDto e) {
        String type = upper(e.getType());
        return HOSTS.stream().filter(type::contains).findFirst().orElse("");
    }

    private String hostType() {
        EntityDto p = playerEntity(current);
        return p == null ? "" : hostKey(p);
    }

    private EntityDto nearestEnemy() {
        EntityDto best = null;
        int bestDist = Integer.MAX_VALUE;
        int px = playerX();
        int py = playerY();
        for (EntityDto e : current.getVisibleEntities()) {
            if (isEnemy(e) && e.getHp() > 0) {
                int d = Math.abs(e.getX() - px) + Math.abs(e.getY() - py);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
        }
        return best;
    }

    /** Whether an enemy seen in both views lost life, or one in reach vanished (killed).
     * Enemies that just walked out of sight are not hits. */
    static boolean enemyLostHp(RunResponse previous, RunResponse next) {
        Map<String, EntityDto> now = new HashMap<>();
        for (EntityDto e : next.getVisibleEntities()) {
            now.put(e.getId(), e);
        }
        EntityDto player = playerEntity(previous);
        for (EntityDto e : previous.getVisibleEntities()) {
            if (!isEnemy(e)) {
                continue;
            }
            EntityDto after = now.get(e.getId());
            if (after != null ? after.getHp() < e.getHp()
                    : player != null && Math.abs(e.getX() - player.getX()) + Math.abs(e.getY() - player.getY()) <= 1) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameTiles(RunResponse a, RunResponse b) {
        List<TileDto> ta = a.getFloor().getTiles();
        List<TileDto> tb = b.getFloor().getTiles();
        if (a.getFloor().getWidth() != b.getFloor().getWidth() || ta.size() != tb.size()) {
            return false;
        }
        for (int i = 0; i < ta.size(); i++) {
            TileDto x = ta.get(i);
            TileDto y = tb.get(i);
            if (x.getX() != y.getX() || x.getY() != y.getY() || x.isShimmering() != y.isShimmering()
                    || !String.valueOf(x.getVisualType()).equals(String.valueOf(y.getVisualType()))) {
                return false;
            }
        }
        return true;
    }

    private void rememberHost() {
        if (!hostless()) {
            hostsUsed.add(capitalise(hostType()));
        }
    }

    private static String upper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String capitalise(String upper) {
        return upper.isEmpty() ? upper : upper.charAt(0) + upper.substring(1).toLowerCase(Locale.ROOT);
    }
}
