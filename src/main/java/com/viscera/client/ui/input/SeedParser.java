package com.viscera.client.ui.input;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Random;

/**
 * Reads the run seed the player types on the profile screen. Accepts a
 * decimal number (for example {@code 12345} or {@code -7}) or hex with a
 * {@code 0x} prefix (for example {@code 0x5EED}, up to 16 hex digits).
 */
public final class SeedParser {

    /** Longest hex seed: 16 digits fill all 64 bits. */
    public static final int MAX_HEX_DIGITS = 16;

    private static final Random RANDOM = new SecureRandom();

    /**
     * The result of reading a seed: either a seed or a message saying what's wrong.
     *
     * @param seed  the seed, only meaningful when {@code error} is {@code null}
     * @param error message for the player, or {@code null} when the text was valid
     */
    public record Result(long seed, String error) {

        /**
         * Whether the text was a valid seed.
         *
         * @return true when there is no error
         */
        public boolean valid() {
            return error == null;
        }
    }

    private SeedParser() {
    }

    /**
     * Reads a seed. Spaces around it and {@code _} between digits are ignored.
     *
     * @param text what the player typed
     * @return the seed, or an error message
     */
    public static Result parse(String text) {
        if (text == null || text.isBlank()) {
            return error("Enter a seed, or press Randomise.");
        }
        String clean = text.trim().replace("_", "");
        String lower = clean.toLowerCase(Locale.ROOT);
        if (lower.startsWith("0x")) {
            String digits = clean.substring(2);
            if (digits.isEmpty() || !digits.matches("[0-9a-fA-F]+")) {
                return error("Hex seeds use only 0-9 and A-F after 0x.");
            }
            if (digits.length() > MAX_HEX_DIGITS) {
                return error("Hex seeds can have at most " + MAX_HEX_DIGITS + " digits.");
            }
            return new Result(Long.parseUnsignedLong(digits, 16), null);
        }
        if (!clean.matches("-?[0-9]+")) {
            return error("Seeds are whole numbers, or hex starting with 0x.");
        }
        try {
            return new Result(Long.parseLong(clean), null);
        } catch (NumberFormatException e) {
            return error("That number is too big for a seed.");
        }
    }

    /**
     * Picks a random seed for the Randomise button.
     *
     * @return a random seed
     */
    public static long random() {
        return RANDOM.nextLong();
    }

    /**
     * Writes a seed the way it is shown to the player, for example {@code 0x5EED}.
     * {@link #parse(String)} reads it back to the same value.
     *
     * @param seed the seed
     * @return the seed as hex with a {@code 0x} prefix
     */
    public static String format(long seed) {
        return "0x" + Long.toHexString(seed).toUpperCase(Locale.ROOT);
    }

    private static Result error(String message) {
        return new Result(0, message);
    }
}
