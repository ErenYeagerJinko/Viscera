package com.viscera.api.controller;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.server.RestRoutes;
import com.viscera.api.server.RouteGroup;
import com.viscera.exception.InvalidCommandException;
import com.viscera.exception.ValidationException;
import com.viscera.service.RunService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * REST routes for game runs. Thin by design: checks the request, calls the
 * {@link RunService} interface, and passes every view through the
 * {@link VisibilityFilter} before it is sent. Exceptions are turned into
 * HTTP statuses by the server's error mapper.
 */
public final class RunController implements RouteGroup {

    /** Hosts a run can start in. */
    public static final Set<String> HOST_TYPES = Set.of("GUARD", "BAT", "SCOUT", "MEDIC");
    /** Commands the run service accepts. */
    public static final Set<String> COMMANDS = Set.of("MOVE", "SKIP", "WAIT", "ATTACK", "EJECT", "ABILITY", "RECALL");
    /** Directions a move can use. */
    public static final Set<String> DIRECTIONS = Set.of("UP", "DOWN", "LEFT", "RIGHT",
            "NORTH", "SOUTH", "EAST", "WEST");

    private final RunService runs;

    /**
     * Creates the controller.
     *
     * @param runs the run service
     */
    public RunController(RunService runs) {
        this.runs = Objects.requireNonNull(runs, "runs");
    }

    /**
     * Adds the run routes to the app.
     *
     * @param app the Javalin app
     */
    @Override
    public void register(Javalin app) {
        app.post(RestRoutes.RUNS, this::start);
        app.post(RestRoutes.RUN_COMMAND, this::command);
        app.get(RestRoutes.RUN_STATE, this::state);
        app.post(RestRoutes.RUN_END, this::end);
        app.post(RestRoutes.RUN_SAVE, this::save);
        app.post(RestRoutes.RUN_RELIC, this::relic);
        app.post(RestRoutes.PROFILE_RESUME, this::resume);
    }

    private void start(Context ctx) throws Exception {
        CreateRunRequest req = ctx.bodyAsClass(CreateRunRequest.class);
        String host = req.getSelectedHostType() == null ? "GUARD"
                : req.getSelectedHostType().trim().toUpperCase(Locale.ROOT);
        if (!HOST_TYPES.contains(host)) {
            throw new ValidationException("Unknown host type. Pick Guard, Bat, Scout or Medic.");
        }
        req.setSelectedHostType(host);
        if (!req.isGuest() && (req.getPlayerId() == null || req.getPlayerId().isBlank())) {
            throw new ValidationException("Pick a profile, or play as a guest.");
        }
        RunResponse view = runs.startNewRun(req);
        ctx.status(HttpStatus.CREATED).json(VisibilityFilter.apply(view));
    }

    private void command(Context ctx) throws Exception {
        String runId = runId(ctx);
        CommandRequest req = ctx.bodyAsClass(CommandRequest.class);
        String type = req.getCommandType() == null ? "" : req.getCommandType().trim().toUpperCase(Locale.ROOT);
        if (!COMMANDS.contains(type)) {
            throw new InvalidCommandException("Unknown command.");
        }
        req.setCommandType(type);
        if ("MOVE".equals(type)) {
            String dir = req.getDirection() == null ? "" : req.getDirection().trim().toUpperCase(Locale.ROOT);
            if (!DIRECTIONS.contains(dir)) {
                throw new ValidationException("Pick a direction to move.");
            }
            req.setDirection(dir);
        }
        ctx.json(VisibilityFilter.apply(runs.processCommand(runId, req)));
    }

    private void state(Context ctx) throws Exception {
        ctx.json(VisibilityFilter.apply(runs.getRunState(runId(ctx))));
    }

    private void end(Context ctx) throws Exception {
        boolean completed = Boolean.parseBoolean(ctx.queryParam("completed"));
        runs.endRun(runId(ctx), completed);
        ctx.status(HttpStatus.NO_CONTENT);
    }

    /** The relic chosen after a floor; it lasts for the rest of the run. */
    private void relic(Context ctx) throws Exception {
        String type = ctx.queryParam("type");
        if (type == null || type.isBlank()) {
            throw new ValidationException("Pick a relic.");
        }
        ctx.json(VisibilityFilter.apply(runs.chooseRelic(runId(ctx), type.trim().toUpperCase(Locale.ROOT))));
    }

    /** Save (or checkpoint with ?keepOpen=true): the run is stored in the profile's save slot. */
    private void save(Context ctx) throws Exception {
        if ("true".equalsIgnoreCase(ctx.queryParam("keepOpen"))) {
            runs.saveCheckpoint(runId(ctx));
        } else {
            runs.saveRun(runId(ctx));
        }
        ctx.status(HttpStatus.NO_CONTENT);
    }

    /** Resumes the profile's saved run under a new run id (D-06). */
    private void resume(Context ctx) throws Exception {
        String playerId = ctx.pathParam("id");
        if (playerId.isBlank()) {
            throw new ValidationException("Missing profile id.");
        }
        ctx.status(HttpStatus.CREATED).json(VisibilityFilter.apply(runs.resumeRun(playerId)));
    }

    private static String runId(Context ctx) throws ValidationException {
        String id = ctx.pathParam("id");
        if (id.isBlank()) {
            throw new ValidationException("Missing run id.");
        }
        return id;
    }
}
