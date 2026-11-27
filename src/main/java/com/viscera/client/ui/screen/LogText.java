package com.viscera.client.ui.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the server's event log into lines a player wants to read. The engine writes for
 * developers ("Moved to (13, 6).", "Target tile is impassable wall: (14, 8)"); the message log
 * shows what happened in plain words, drops the step-by-step noise and never shows coordinates.
 * It also says how a run ended, for the game-over screen.
 */
final class LogText {

    /** What the log says when a wall blocks a step; the screen also nudges the view. */
    static final String WALL = "A wall blocks the way.";

    private static final Pattern MOVED = Pattern.compile("^Moved to \\(\\d+, \\d+\\)\\.$");
    private static final Pattern RUN_START = Pattern.compile("^Run initiated\\. Floor (\\d+) generated from seed .*$");
    private static final Pattern EMERGED = Pattern.compile(
            "^Parasite emerged at \\(\\d+, \\d+\\)\\. Approach and possess the (\\w+) host at \\(\\d+, \\d+\\)!?$");
    private static final Pattern SECTION = Pattern.compile("^Section (\\d+) of (\\d+): memorise the layout\\.$");
    private static final Pattern ATTACK = Pattern.compile("^Attacked (.+?) for (\\d+) damage\\.( .+ was defeated!)?$");
    private static final Pattern POSSESSED = Pattern.compile("^Possessed (.+)\\.$");
    private static final Pattern TRANSFORMED = Pattern.compile("^Transformed into (.+)!$");
    private static final Pattern DESCENDED = Pattern.compile("^Descended to Floor (\\d+)\\.$");
    private static final Pattern COORDINATES = Pattern.compile("\\s*(at\\s*)?\\(\\d+, \\d+\\)");

    /** How a run can end, for the game-over screen. */
    enum Ending {
        /** Out of time without a host. */
        NO_HOST("Your host gave out and the parasite found no new body in time.",
                "When your host's life runs low, walk into a spare host: you jump straight into it."),
        /** Killed outright. */
        KILLED("The parasite was killed.",
                "Watch the red squares: an enemy strikes the marked tile next turn, so step off it."),
        /** Anything else, or not known. */
        OTHER("The run is over.", "Use the preview to memorise the way to the exit, and recall when unsure.");

        private final String cause;
        private final String tip;

        Ending(String cause, String tip) {
            this.cause = cause;
            this.tip = tip;
        }

        /** What ended the run, in a sentence. */
        String cause() {
            return cause;
        }

        /** One thing to try next time. */
        String tip() {
            return tip;
        }
    }

    private LogText() {
    }

    /**
     * The player's version of a log line.
     *
     * @param line a line from the server's log
     * @return the line to show, or null when it is only noise (a plain step)
     */
    /** What the engine says when Trust runs out and the host throws the parasite out. */
    static final String REBELLION = "Your host no longer trusts you";

    static String friendly(String line) {
        if (line == null || line.isBlank()) {
            return null;
        }
        String text = line.trim();
        int rebellion = text.indexOf(REBELLION);
        if (rebellion > 0) {
            // the engine adds the rebellion to the turn's own line: say both, the move left out
            String before = friendly(text.substring(0, rebellion));
            return (before == null ? "" : before + " ") + "Your host has lost all trust in you and throws you out!";
        }
        if (MOVED.matcher(text).matches()) {
            return null; // the map already shows the step
        }
        Matcher m;
        if ((m = RUN_START.matcher(text)).matches()) {
            return "Floor " + m.group(1) + " begins.";
        }
        if ((m = EMERGED.matcher(text)).matches()) {
            String host = capital(m.group(1));
            return "You crawl out beside " + article(host) + " " + host + ". Step into it to take it over.";
        }
        if ((m = SECTION.matcher(text)).matches()) {
            return "Section " + m.group(1) + " of " + m.group(2) + ". Memorise the layout while it's shown.";
        }
        if ((m = ATTACK.matcher(text)).matches()) {
            String enemy = m.group(1);
            return "You hit the " + enemy + " for " + m.group(2) + "." + (m.group(3) != null ? " It dies." : "");
        }
        if ((m = POSSESSED.matcher(text)).matches()) {
            return "You take over the " + m.group(1) + ".";
        }
        if ((m = TRANSFORMED.matcher(text)).matches()) {
            return "You leap into the " + m.group(1) + ".";
        }
        if ((m = DESCENDED.matcher(text)).matches()) {
            return "You descend to floor " + m.group(1) + ".";
        }
        if (text.startsWith("Target tile is impassable wall")) {
            return WALL;
        }
        if (text.startsWith("Target position out of bounds")) {
            return "You can't go further that way.";
        }
        return switch (text) {
            case "Player waited a turn." -> "You wait.";
            case "Parasite expired without a host." -> "With no host, the parasite withers away.";
            case "Parasite perished. Game over.", "Parasite is deceased." -> "The parasite is dead.";
            case "Floor completed successfully!" -> "Floor cleared!";
            case "Your host no longer trusts you and casts you out!" -> "Your host has lost all trust in you and throws you out!";
            default -> COORDINATES.matcher(text).replaceAll("");
        };
    }

    /**
     * The player's version of several lines, with the noise left out.
     *
     * @param lines lines from the server's log
     * @return the lines to show
     */
    static List<String> friendly(List<String> lines) {
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            String shown = friendly(line);
            if (shown != null && !shown.isBlank()) {
                out.add(shown);
            }
        }
        return out;
    }

    /**
     * How the run ended, from the last lines of the server's log.
     *
     * @param lines the server's log
     * @return the ending
     */
    static Ending ending(List<String> lines) {
        for (int i = lines.size() - 1; i >= 0 && i >= lines.size() - 4; i--) {
            String line = lines.get(i);
            if (line.contains("expired without a host")) {
                return Ending.NO_HOST;
            }
            if (line.contains("perished") || line.contains("deceased")) {
                return Ending.KILLED;
            }
        }
        return Ending.OTHER;
    }

    private static String capital(String word) {
        String lower = word.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static String article(String word) {
        return "AEIOU".indexOf(Character.toUpperCase(word.charAt(0))) >= 0 ? "an" : "a";
    }
}
