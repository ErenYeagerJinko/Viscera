package com.viscera.api.controller;

import com.viscera.api.dto.CreateProfileRequest;
import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.SettingsDto;
import com.viscera.api.server.RestRoutes;
import com.viscera.api.server.RouteGroup;
import com.viscera.exception.ValidationException;
import com.viscera.service.LeaderboardService;
import com.viscera.service.ProfileService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Objects;

/**
 * REST routes for player profiles: list, create, read, delete, settings and
 * run history. Thin: checks the request, calls the service interfaces, and
 * leaves error statuses to the server's error mapper.
 */
public final class ProfileController implements RouteGroup {

    private final ProfileService profiles;
    private final LeaderboardService leaderboard;

    /**
     * Creates the controller.
     *
     * @param profiles    the profile service
     * @param leaderboard the leaderboard service, for a profile's run history
     */
    public ProfileController(ProfileService profiles, LeaderboardService leaderboard) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
    }

    /**
     * Adds the profile routes to the app.
     *
     * @param app the Javalin app
     */
    @Override
    public void register(Javalin app) {
        app.get(RestRoutes.PROFILES, ctx -> ctx.json(profiles.getAllProfiles()));
        app.post(RestRoutes.PROFILES, this::create);
        app.get(RestRoutes.PROFILE, ctx -> ctx.json(profiles.getProfile(id(ctx))));
        app.delete(RestRoutes.PROFILE, ctx -> {
            profiles.deleteProfile(id(ctx));
            ctx.status(HttpStatus.NO_CONTENT);
        });
        app.get(RestRoutes.PROFILE_SETTINGS, this::getSettings);
        app.put(RestRoutes.PROFILE_SETTINGS, this::putSettings);
        app.get(RestRoutes.PROFILE_HISTORY, ctx -> ctx.json(leaderboard.getPlayerHistory(id(ctx))));
    }

    private void create(Context ctx) throws Exception {
        CreateProfileRequest req = ctx.bodyAsClass(CreateProfileRequest.class);
        if (req.getUsername() == null || req.getUsername().isBlank()) {
            throw new ValidationException("Enter a name for the profile.");
        }
        ProfileDto created = profiles.createProfile(req.getUsername().trim());
        ctx.status(HttpStatus.CREATED).json(created);
    }

    private void getSettings(Context ctx) throws Exception {
        ProfileDto p = profiles.getProfile(id(ctx));
        ctx.json(new SettingsDto(p.getVolume(), p.getKeyBindingsJson(), p.isColorblindMode(), p.isReducedMotion()));
    }

    private void putSettings(Context ctx) throws Exception {
        SettingsDto settings = ctx.bodyAsClass(SettingsDto.class);
        profiles.updateSettings(id(ctx), settings);
        ctx.json(settings);
    }

    private static String id(Context ctx) throws ValidationException {
        String id = ctx.pathParam("id");
        if (id.isBlank()) {
            throw new ValidationException("Missing profile id.");
        }
        return id;
    }
}
