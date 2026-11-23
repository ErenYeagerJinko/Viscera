package com.viscera.api.server;

import io.javalin.Javalin;

/**
 * A set of routes that can be added to the {@link ApiServer}. Paths are
 * relative to {@link ApiServer#CONTEXT_PATH}.
 */
@FunctionalInterface
public interface RouteGroup {

    /**
     * Adds this group's routes to the app.
     *
     * @param app the Javalin app to add routes to
     */
    void register(Javalin app);
}
