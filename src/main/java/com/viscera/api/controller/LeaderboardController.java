package com.viscera.api.controller;

import com.viscera.api.server.RestRoutes;
import com.viscera.api.server.RouteGroup;
import com.viscera.exception.ValidationException;
import com.viscera.service.LeaderboardService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.Objects;

/**
 * REST routes for the leaderboard and the per-host statistics.
 */
public final class LeaderboardController implements RouteGroup {

    /** Runs returned when the client doesn't ask for a number. */
    public static final int DEFAULT_LIMIT = 10;
    /** Most runs the client can ask for at once. */
    public static final int MAX_LIMIT = 100;

    private final LeaderboardService leaderboard;

    /**
     * Creates the controller.
     *
     * @param leaderboard the leaderboard service
     */
    public LeaderboardController(LeaderboardService leaderboard) {
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
    }

    /**
     * Adds the leaderboard routes to the app.
     *
     * @param app the Javalin app
     */
    @Override
    public void register(Javalin app) {
        app.get(RestRoutes.LEADERBOARD, this::top);
        app.get(RestRoutes.HOST_STATS, ctx -> ctx.json(leaderboard.getAnalytics()));
    }

    private void top(Context ctx) throws Exception {
        ctx.json(leaderboard.getGlobalLeaderboard(limit(ctx.queryParam("limit"))));
    }

    static int limit(String raw) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_LIMIT;
        }
        try {
            int n = Integer.parseInt(raw.trim());
            if (n < 1 || n > MAX_LIMIT) {
                throw new ValidationException("limit must be between 1 and " + MAX_LIMIT + ".");
            }
            return n;
        } catch (NumberFormatException e) {
            throw new ValidationException("limit must be a whole number.");
        }
    }
}
