package com.viscera.client.ui.state;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Profiles kept in memory on the client, standing in for the server until
 * the UI is connected. Everything is lost when the game closes.
 */
public final class ProfileStore {

    /** Longest allowed profile name. */
    public static final int MAX_NAME_LENGTH = 20;

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9 _-]{1," + MAX_NAME_LENGTH + "}");
    private static final ProfileStore SHARED = withSamples();

    /**
     * One profile as the profile screen shows it.
     *
     * @param id          stable id
     * @param name        display name
     * @param runsPlayed  finished runs
     * @param bestScore   best total score
     * @param hasSavedRun true when there is a run to resume
     */
    public record Profile(String id, String name, int runsPlayed, long bestScore, boolean hasSavedRun, int highestFloor) {
        /** Convenience constructor defaulting {@code highestFloor} to 1. */
        public Profile(String id, String name, int runsPlayed, long bestScore, boolean hasSavedRun) {
            this(id, name, runsPlayed, bestScore, hasSavedRun, 1);
        }
    }

    /**
     * The result of a create or rename: the profile, or a message for the player.
     *
     * @param profile the profile, or {@code null} on error
     * @param error   message for the player, or {@code null} on success
     */
    public record Result(Profile profile, String error) {

        /**
         * Whether the change was made.
         *
         * @return true on success
         */
        public boolean ok() {
            return error == null;
        }
    }

    private final Map<String, Profile> profiles = new LinkedHashMap<>();
    private int nextId = 1;

    /**
     * Creates an empty store.
     */
    public ProfileStore() {
        // empty
    }

    /**
     * The store shared by all screens while the game is running, filled with
     * a few sample profiles.
     *
     * @return the shared store
     */
    public static ProfileStore shared() {
        return SHARED;
    }

    private static ProfileStore withSamples() {
        ProfileStore store = new ProfileStore();
        store.add("Eren", 3, 2140, true, 3);
        store.add("Mikasa", 5, 3385, false, 4);
        store.add("Armin", 1, 610, false, 1);
        return store;
    }

    private void add(String name, int runs, long best, boolean saved, int highestFloor) {
        String id = "p" + nextId++;
        profiles.put(id, new Profile(id, name, runs, best, saved, highestFloor));
    }

    /**
     * All profiles in the order they were created.
     *
     * @return the profiles
     */
    public List<Profile> list() {
        return List.copyOf(profiles.values());
    }

    /**
     * Profiles sorted by best score, highest first, for a quick leaderboard.
     *
     * @return the profiles
     */
    public List<Profile> byBestScore() {
        List<Profile> sorted = new ArrayList<>(profiles.values());
        sorted.sort(Comparator.comparingLong(Profile::bestScore).reversed());
        return sorted;
    }

    /**
     * Finds a profile.
     *
     * @param id profile id
     * @return the profile, or empty if it doesn't exist
     */
    public Optional<Profile> find(String id) {
        return Optional.ofNullable(profiles.get(id));
    }

    /**
     * Creates a profile.
     *
     * @param name the name typed by the player
     * @return the new profile, or an error message
     */
    public Result create(String name) {
        String error = checkName(name, null);
        if (error != null) {
            return new Result(null, error);
        }
        String id = "p" + nextId++;
        Profile profile = new Profile(id, name.trim(), 0, 0, false);
        profiles.put(id, profile);
        return new Result(profile, null);
    }

    /**
     * Renames a profile. Its history stays with it.
     *
     * @param id      profile id
     * @param newName the new name
     * @return the renamed profile, or an error message
     */
    public Result rename(String id, String newName) {
        Profile old = profiles.get(id);
        if (old == null) {
            return new Result(null, "That profile no longer exists.");
        }
        String error = checkName(newName, id);
        if (error != null) {
            return new Result(null, error);
        }
        Profile renamed = new Profile(id, newName.trim(), old.runsPlayed(), old.bestScore(), old.hasSavedRun());
        profiles.put(id, renamed);
        return new Result(renamed, null);
    }

    /**
     * Deletes a profile.
     *
     * @param id profile id
     * @return true if it existed
     */
    public boolean delete(String id) {
        return profiles.remove(id) != null;
    }

    /**
     * Clears a profile's records (runs played, best score, saved run) but keeps the profile.
     *
     * @param id profile id
     * @return true if the profile exists
     */
    public boolean resetRecords(String id) {
        Profile p = profiles.get(id);
        if (p == null) {
            return false;
        }
        profiles.put(id, new Profile(id, p.name(), 0, 0, false));
        return true;
    }

    /**
     * Marks a profile's saved run as used, after it is resumed.
     *
     * @param id profile id
     */
    public void clearSavedRun(String id) {
        Profile p = profiles.get(id);
        if (p != null) {
            profiles.put(id, new Profile(id, p.name(), p.runsPlayed(), p.bestScore(), false));
        }
    }

    private String checkName(String name, String ignoreId) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            return "Enter a name.";
        }
        if (!NAME.matcher(trimmed).matches()) {
            return "Names can be up to " + MAX_NAME_LENGTH + " letters, numbers, spaces, - or _.";
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        for (Profile p : profiles.values()) {
            if (!p.id().equals(ignoreId) && p.name().toLowerCase(Locale.ROOT).equals(lower)) {
                return "A profile called " + p.name() + " already exists.";
            }
        }
        return null;
    }
}
