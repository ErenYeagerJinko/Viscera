package com.viscera.api.controller;

import com.viscera.api.dto.AdminTokenDto;
import com.viscera.api.server.RestRoutes;
import com.viscera.exception.AuthenticationException;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Admin session tokens. A token is handed out after a successful login,
 * lasts {@link #LIFETIME}, and is checked on every admin route. Tokens live
 * in memory only, so they end when the game closes.
 */
public final class AdminTokens {

    /** How long a token stays valid. */
    public static final Duration LIFETIME = Duration.ofMinutes(30);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final Map<String, Long> expiries = new ConcurrentHashMap<>();
    private final Clock clock;

    /**
     * Creates a store using the system clock.
     */
    public AdminTokens() {
        this(Clock.systemUTC());
    }

    /**
     * Creates a store with a given clock, for tests.
     *
     * @param clock clock used for expiry
     */
    public AdminTokens(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Hands out a new token.
     *
     * @return the token and its expiry time
     */
    public AdminTokenDto issue() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long expiresAt = clock.millis() + LIFETIME.toMillis();
        expiries.put(token, expiresAt);
        return new AdminTokenDto(token, expiresAt);
    }

    /**
     * Checks the {@code Authorization} header of a request.
     *
     * @param authorization the header value, may be {@code null}
     * @throws AuthenticationException if there is no valid, unexpired token
     */
    public void check(String authorization) throws AuthenticationException {
        String token = tokenFrom(authorization);
        Long expiresAt = token == null ? null : expiries.get(token);
        if (expiresAt == null) {
            throw new AuthenticationException("Please log in as admin.");
        }
        if (expiresAt < clock.millis()) {
            expiries.remove(token);
            throw new AuthenticationException("Your admin session has expired. Please log in again.");
        }
    }

    /**
     * Ends a session, for example on log out. Unknown tokens are ignored.
     *
     * @param authorization the header value, may be {@code null}
     */
    public void revoke(String authorization) {
        String token = tokenFrom(authorization);
        if (token != null) {
            expiries.remove(token);
        }
    }

    private static String tokenFrom(String authorization) {
        if (authorization == null || !authorization.startsWith(RestRoutes.BEARER_PREFIX)) {
            return null;
        }
        String token = authorization.substring(RestRoutes.BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}
