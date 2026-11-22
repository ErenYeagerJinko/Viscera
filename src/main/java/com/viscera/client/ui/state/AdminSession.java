package com.viscera.client.ui.state;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Admin login for the admin screen. Until the screen is connected to the
 * server's admin login, it checks against a local development account
 * ({@code admin} / {@code admin}). After several wrong tries in a row,
 * login is locked for a short time.
 */
public final class AdminSession {

    /** Wrong tries allowed before login is locked. */
    public static final int MAX_ATTEMPTS = 5;
    /** How long login stays locked. */
    public static final Duration LOCKOUT = Duration.ofSeconds(30);

    private static final String DEV_USER = "admin";
    private static final String DEV_PASSWORD = "admin";

    private final Clock clock;
    private int failures;
    private Instant lockedUntil = Instant.MIN;
    private boolean loggedIn;

    /**
     * Creates a session using the system clock.
     */
    public AdminSession() {
        this(Clock.systemUTC());
    }

    /**
     * Creates a session with a given clock, for tests.
     *
     * @param clock clock used for the lockout
     */
    public AdminSession(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Tries to log in.
     *
     * @param username typed user name
     * @param password typed password; the array is cleared afterwards
     * @return {@code null} on success, otherwise a message for the admin
     */
    public String login(String username, char[] password) {
        try {
            Instant now = clock.instant();
            if (now.isBefore(lockedUntil)) {
                long seconds = Math.max(1, Duration.between(now, lockedUntil).toSeconds());
                return "Too many wrong tries. Try again in " + seconds + " seconds.";
            }
            if (username == null || username.isBlank() || password == null || password.length == 0) {
                return "Enter a username and password.";
            }
            if (DEV_USER.equals(username.trim()) && DEV_PASSWORD.equals(new String(password))) {
                failures = 0;
                loggedIn = true;
                return null;
            }
            failures++;
            if (failures >= MAX_ATTEMPTS) {
                failures = 0;
                lockedUntil = now.plus(LOCKOUT);
                return "Too many wrong tries. Login is locked for " + LOCKOUT.toSeconds() + " seconds.";
            }
            return "Wrong username or password.";
        } finally {
            if (password != null) {
                java.util.Arrays.fill(password, '\0');
            }
        }
    }

    /**
     * Whether the admin is logged in.
     *
     * @return true after a successful login
     */
    public boolean isLoggedIn() {
        return loggedIn;
    }

    /**
     * Logs out.
     */
    public void logout() {
        loggedIn = false;
    }
}
