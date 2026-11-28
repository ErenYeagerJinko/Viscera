package com.viscera.client.ui.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Relics, finished runs and per-host statistics shown by the leaderboard,
 * run summary and relic dialog. Sample data stands in for the server until
 * the UI is connected.
 */
public final class RunRecords {

    /** Relics offered after each floor (GDD). */
    public static final int RELIC_OFFERS = 3;

    /**
     * A relic the player can pick after a floor.
     *
     * @param id          relic id
     * @param name        display name
     * @param description what it does
     */
    public record Relic(String id, String name, String description) {
    }

    /**
     * One finished run on the leaderboard or in a profile's history.
     *
     * @param profileName   who played it
     * @param score         total score
     * @param seed          run seed
     * @param floorsCleared floors cleared
     * @param victory       true when the Warden was beaten
     */
    public record RunRecord(String profileName, long score, long seed, int floorsCleared, boolean victory) {
    }

    /**
     * Totals for one host type.
     *
     * @param host        host name
     * @param possessions times possessed
     * @param liesCaught  lies caught in this host
     * @param deaths      times it died while possessed
     */
    public record HostStat(String host, int possessions, int liesCaught, int deaths) {
    }

    /**
     * One cleared floor in a run summary.
     *
     * @param floor        floor number
     * @param hostLifeLeft host life when the floor was cleared
     * @param turns        turns taken
     * @param par          par for the floor
     * @param liesCaught   lies caught on the floor
     * @param relic        relic taken after the floor, or {@code null}
     */
    public record FloorResult(int floor, int hostLifeLeft, int turns, int par, int liesCaught, String relic) {

        /**
         * This floor's score.
         *
         * @return the GDD floor score
         */
        public int score() {
            return ScoreFormula.floorScore(hostLifeLeft, par, turns, liesCaught);
        }
    }

    /**
     * Everything the run summary shows.
     *
     * @param seed      run seed
     * @param label     who played, for example the profile name or "Guest"
     * @param floors    cleared floors in order
     * @param hostsUsed hosts possessed during the run, in order
     * @param victory   true when the run was won
     * @param cause     what ended the run, or null when it was won or left
     * @param tip       one thing to try next time, or null
     * @param endFloor  the floor the run ended on, or 0 when not known
     */
    public record RunSummary(long seed, String label, List<FloorResult> floors, List<String> hostsUsed,
                             boolean victory, String cause, String tip, int endFloor, int runLies, long runScore) {

        /**
         * A summary with explicit endFloor and default lies/score calculated from floors.
         *
         * @param seed      run seed
         * @param label     who played
         * @param floors    cleared floors
         * @param hostsUsed hosts possessed
         * @param victory   whether the run was won
         * @param cause     what ended the run, or null
         * @param tip       one thing to try next time, or null
         * @param endFloor  the floor the run ended on, or 0 when not known
         */
        public RunSummary(long seed, String label, List<FloorResult> floors, List<String> hostsUsed,
                          boolean victory, String cause, String tip, int endFloor) {
            this(seed, label, floors, hostsUsed, victory, cause, tip, endFloor, -1, -1);
        }

        /**
         * A summary with explicit total lies and default score calculated from floors.
         *
         * @param seed      run seed
         * @param label     who played
         * @param floors    cleared floors
         * @param hostsUsed hosts possessed
         * @param victory   whether the run was won
         * @param cause     what ended the run, or null
         * @param tip       one thing to try next time, or null
         * @param endFloor  the floor the run ended on, or 0 when not known
         * @param runLies   total lies caught across the run, or -1 to sum cleared floors
         */
        public RunSummary(long seed, String label, List<FloorResult> floors, List<String> hostsUsed,
                          boolean victory, String cause, String tip, int endFloor, int runLies) {
            this(seed, label, floors, hostsUsed, victory, cause, tip, endFloor, runLies, -1);
        }

        /**
         * A summary that doesn't say which floor the run ended on.
         *
         * @param seed      run seed
         * @param label     who played
         * @param floors    cleared floors
         * @param hostsUsed hosts possessed
         * @param victory   whether the run was won
         * @param cause     what ended the run, or null
         * @param tip       one thing to try next time, or null
         */
        public RunSummary(long seed, String label, List<FloorResult> floors, List<String> hostsUsed,
                          boolean victory, String cause, String tip) {
            this(seed, label, floors, hostsUsed, victory, cause, tip, 0, -1, -1);
        }

        /**
         * A summary without a cause of death, for a won or abandoned run.
         *
         * @param seed      run seed
         * @param label     who played
         * @param floors    cleared floors
         * @param hostsUsed hosts possessed
         * @param victory   whether the run was won
         */
        public RunSummary(long seed, String label, List<FloorResult> floors, List<String> hostsUsed,
                          boolean victory) {
            this(seed, label, floors, hostsUsed, victory, null, null, 0, -1, -1);
        }

        /**
         * Copies the lists so the record stays immutable.
         *
         * @param seed      run seed
         * @param label     who played
         * @param floors    cleared floors
         * @param hostsUsed hosts possessed
         * @param victory   whether the run was won
         * @param cause     what ended the run, or null
         * @param tip       one thing to try next time, or null
         * @param endFloor  the floor the run ended on, or 0 when not known
         * @param runLies   total lies caught across the run, or -1 to sum cleared floors
         * @param runScore  total score across the run, or -1 to sum cleared floors
         */
        public RunSummary {
            floors = List.copyOf(floors);
            hostsUsed = List.copyOf(hostsUsed);
        }

        /**
         * Sum of the floor scores, or explicit run score if higher.
         *
         * @return the total score
         */
        public long total() {
            long floorSum = floors.stream().mapToLong(FloorResult::score).sum();
            return runScore >= 0 ? Math.max(runScore, floorSum) : floorSum;
        }

        /**
         * Lies caught over the whole run.
         *
         * @return the number of lies
         */
        public int totalLies() {
            int floorSum = floors.stream().mapToInt(FloorResult::liesCaught).sum();
            return runLies >= 0 ? Math.max(runLies, floorSum) : floorSum;
        }
    }

    private static final List<Relic> CATALOG = List.of(
            // the engine's relics (engine.model.RelicType), so a choice can be sent to the server as is
            new Relic("IRON_PLATING", "Iron Plating", "Take 1 less damage from every hit."),
            new Relic("SENSORY_WEB", "Sensory Web", "You verify tiles 1 step further away."),
            new Relic("LIE_DETECTOR_OPTIC", "Lie Detector Optic", "Caught lies cost half as much trust."),
            new Relic("PHANTOM_STRIDE", "Phantom Stride", "Enemies notice you 1 tile later."),
            new Relic("VIRAL_SYMBIOSIS", "Viral Symbiosis", "Less life drain, and swapping hosts strains them less."),
            new Relic("CHRONO_ANCHOR", "Chrono Anchor", "One extra recall on every floor."));

    private RunRecords() {
    }

    /**
     * All six relics.
     *
     * @return the relics
     */
    public static List<Relic> catalog() {
        return CATALOG;
    }

    /**
     * Picks the relics offered after a floor. The same seed and floor always
     * give the same offer, and relics already owned aren't offered again.
     *
     * @param seed  run seed
     * @param floor floor just cleared
     * @param owned ids of relics already taken
     * @return up to three relics
     */
    public static List<Relic> offer(long seed, int floor, List<String> owned) {
        List<Relic> pool = new ArrayList<>();
        for (Relic r : CATALOG) {
            if (!owned.contains(r.id())) {
                pool.add(r);
            }
        }
        Collections.shuffle(pool, new Random(seed * 31 + floor));
        return List.copyOf(pool.subList(0, Math.min(RELIC_OFFERS, pool.size())));
    }

    /**
     * Sample finished runs.
     *
     * @return runs, best first
     */
    public static List<RunRecord> sampleRuns() {
        List<RunRecord> runs = new ArrayList<>(List.of(
                new RunRecord("Mikasa", 3385, 0x5EEDL, 6, true),
                new RunRecord("Eren", 2140, 12345L, 4, false),
                new RunRecord("Mikasa", 1902, 777L, 3, false),
                new RunRecord("Eren", 1210, 42L, 2, false),
                new RunRecord("Armin", 610, 9001L, 1, false)));
        runs.sort(Comparator.comparingLong(RunRecord::score).reversed());
        return List.copyOf(runs);
    }

    /**
     * The finished runs shown by the leaderboard, best first. Starts with the
     * sample runs; the admin screen can delete from it.
     *
     * @return the current runs
     */
    public static List<RunRecord> runs() {
        List<RunRecord> sorted = new ArrayList<>(Live.RUNS);
        sorted.sort(Comparator.comparingLong(RunRecord::score).reversed());
        return List.copyOf(sorted);
    }

    /**
     * Deletes one run record.
     *
     * @param run the run to delete
     * @return true if it was there
     */
    public static boolean deleteRun(RunRecord run) {
        return Live.RUNS.remove(run);
    }

    /**
     * Deletes every run of a profile, for example when the profile is reset or deleted.
     *
     * @param profileName the profile's name
     * @return how many runs were deleted
     */
    public static int deleteRunsOf(String profileName) {
        int before = Live.RUNS.size();
        Live.RUNS.removeIf(r -> r.profileName().equals(profileName));
        return before - Live.RUNS.size();
    }

    // holder so the live list is only built when first used
    private static final class Live {
        static final List<RunRecord> RUNS = new java.util.concurrent.CopyOnWriteArrayList<>(sampleRuns());
    }

    /**
     * Sample per-host statistics.
     *
     * @return one entry per host
     */
    public static List<HostStat> sampleHostStats() {
        return List.of(
                new HostStat("Guard", 14, 9, 3),
                new HostStat("Bat", 6, 7, 2),
                new HostStat("Scout", 8, 4, 4),
                new HostStat("Medic", 5, 3, 1));
    }
}
