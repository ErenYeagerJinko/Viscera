package com.viscera.api.controller;

import com.viscera.api.dto.AdminLoginRequest;
import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.api.server.RestRoutes;
import com.viscera.api.server.RouteGroup;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.ContentDefinitionEntity;
import com.viscera.service.AdminService;
import com.viscera.service.ProfileService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.List;
import java.util.Objects;

/**
 * REST routes for the admin tools: log in and out, read and change balance
 * values, delete a profile, and remove an invalid score. Every route except
 * login needs a valid token from {@link AdminTokens}.
 */
public final class AdminController implements RouteGroup {

    private final AdminService admin;
    private final ProfileService profiles;
    private final AdminTokens tokens;

    /**
     * Creates the controller.
     *
     * @param admin    the admin service
     * @param profiles the profile service, for deleting profiles
     * @param tokens   where admin sessions are kept
     */
    public AdminController(AdminService admin, ProfileService profiles, AdminTokens tokens) {
        this.admin = Objects.requireNonNull(admin, "admin");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
    }

    /**
     * Adds the admin routes to the app.
     *
     * @param app the Javalin app
     */
    @Override
    public void register(Javalin app) {
        app.post(RestRoutes.ADMIN_LOGIN, this::login);
        app.post(RestRoutes.ADMIN_LOGOUT, ctx -> {
            tokens.revoke(ctx.header(RestRoutes.AUTH_HEADER));
            ctx.status(HttpStatus.NO_CONTENT);
        });
        app.get(RestRoutes.ADMIN_CONTENT, ctx -> {
            requireAdmin(ctx);
            ctx.json(content());
        });
        app.put(RestRoutes.ADMIN_CONTENT, this::updateContent);
        app.delete(RestRoutes.ADMIN_PROFILE, ctx -> {
            requireAdmin(ctx);
            profiles.deleteProfile(ctx.pathParam("id"));
            ctx.status(HttpStatus.NO_CONTENT);
        });
        app.delete(RestRoutes.ADMIN_RUN, ctx -> {
            requireAdmin(ctx);
            admin.purgeInvalidScore(ctx.pathParam("id"));
            ctx.status(HttpStatus.NO_CONTENT);
        });
    }

    private void login(Context ctx) throws Exception {
        AdminLoginRequest req = ctx.bodyAsClass(AdminLoginRequest.class);
        if (req.getUsername() == null || req.getUsername().isBlank()
                || req.getPassword() == null || req.getPassword().isEmpty()) {
            throw new ValidationException("Enter a username and password.");
        }
        if (!admin.authenticate(req.getUsername().trim(), req.getPassword())) {
            throw new AuthenticationException("Wrong username or password.");
        }
        ctx.json(tokens.issue());
    }

    private void updateContent(Context ctx) throws Exception {
        requireAdmin(ctx);
        ContentUpdateDto update = ctx.bodyAsClass(ContentUpdateDto.class);
        if (update.getName() == null || update.getName().isBlank()) {
            throw new ValidationException("Pick which content to change.");
        }
        admin.updateGameContent(update);
        ctx.json(content());
    }

    private List<ContentUpdateDto> content() throws Exception {
        // database entities never leave the server; only the editable values are sent
        return admin.getAllContent().stream().map(AdminController::toDto).toList();
    }

    static ContentUpdateDto toDto(ContentDefinitionEntity e) {
        return new ContentUpdateDto(e.getName(), e.getBaseHp(), e.getCooldown(), e.getAccuracy(), e.getCost());
    }

    private void requireAdmin(Context ctx) throws AuthenticationException {
        tokens.check(ctx.header(RestRoutes.AUTH_HEADER));
    }
}
