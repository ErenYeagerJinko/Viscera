package com.viscera.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.FloorDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import com.viscera.api.server.ApiServer;
import com.viscera.api.server.ErrorMapper;
import com.viscera.api.server.RestRoutes;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.SnapshotCorruptedException;
import com.viscera.exception.ValidationException;
import com.viscera.service.RunService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RunControllerTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newHttpClient();
    private RunService runs;
    private ApiServer server;
    private String base;

    private static RunResponse view(TileDto... tiles) {
        return new RunResponse("run-1", 1, 0, 0f, 100, 0, new FloorDto(3, 1, List.of(tiles)),
                List.of(), List.of("Floor 1."), false, false);
    }

    @BeforeEach
    void start() {
        runs = mock(RunService.class);
        server = new ApiServer(List.of(new RunController(runs)));
        base = "http://127.0.0.1:" + server.start(0) + ApiServer.CONTEXT_PATH;
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> r) throws Exception {
        return mapper.readTree(r.body());
    }

    @Test
    void startGuestRunReturns201AndNormalisesTheHost() throws Exception {
        when(runs.startNewRun(any())).thenReturn(view(new TileDto(0, 0, "FLOOR", false, true)));

        HttpResponse<String> r = send("POST", RestRoutes.RUNS, "{\"seed\":42,\"selectedHostType\":\"bat\",\"guest\":true}");

        assertEquals(201, r.statusCode());
        assertEquals("run-1", json(r).get("runId").asText());
        ArgumentCaptor<CreateRunRequest> req = ArgumentCaptor.forClass(CreateRunRequest.class);
        verify(runs).startNewRun(req.capture());
        assertEquals("BAT", req.getValue().getSelectedHostType());
        assertEquals(42L, req.getValue().getSeed());
    }

    @Test
    void unknownHostIs400AndServiceIsNotCalled() throws Exception {
        HttpResponse<String> r = send("POST", RestRoutes.RUNS, "{\"selectedHostType\":\"DRAGON\",\"guest\":true}");

        assertEquals(400, r.statusCode());
        assertTrue(json(r).get("message").asText().contains("Unknown host type"));
        verify(runs, never()).startNewRun(any());
    }

    @Test
    void profileRunNeedsAPlayerId() throws Exception {
        assertEquals(400, send("POST", RestRoutes.RUNS, "{\"guest\":false}").statusCode());
    }

    @Test
    void moveIsPassedOnInUpperCase() throws Exception {
        when(runs.processCommand(eq("run-1"), any())).thenReturn(view());

        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_COMMAND, "run-1"),
                "{\"commandType\":\"move\",\"direction\":\"up\"}");

        assertEquals(200, r.statusCode());
        ArgumentCaptor<CommandRequest> req = ArgumentCaptor.forClass(CommandRequest.class);
        verify(runs).processCommand(eq("run-1"), req.capture());
        assertEquals("MOVE", req.getValue().getCommandType());
        assertEquals("UP", req.getValue().getDirection());
    }

    @Test
    void unknownCommandIs400() throws Exception {
        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_COMMAND, "run-1"),
                "{\"commandType\":\"TELEPORT\"}");

        assertEquals(400, r.statusCode());
        assertEquals("Unknown command.", json(r).get("message").asText());
    }

    @Test
    void moveWithoutDirectionIs400() throws Exception {
        assertEquals(400, send("POST", RestRoutes.path(RestRoutes.RUN_COMMAND, "run-1"),
                "{\"commandType\":\"MOVE\"}").statusCode());
    }

    @Test
    void malformedBodyIs400() throws Exception {
        assertEquals(400, send("POST", RestRoutes.RUNS, "{not json").statusCode());
    }

    @Test
    void missingRunIs404WithTheServiceMessage() throws Exception {
        when(runs.getRunState("nope")).thenThrow(new RunNotFoundException("That run doesn't exist."));

        HttpResponse<String> r = send("GET", RestRoutes.path(RestRoutes.RUN_STATE, "nope"), null);

        assertEquals(404, r.statusCode());
        assertEquals("That run doesn't exist.", json(r).get("message").asText());
    }

    @Test
    void unexpectedErrorIsGeneric500WithoutDetails() throws Exception {
        when(runs.getRunState("run-1")).thenThrow(new IllegalStateException("db password is hunter2"));

        HttpResponse<String> r = send("GET", RestRoutes.path(RestRoutes.RUN_STATE, "run-1"), null);

        assertEquals(500, r.statusCode());
        assertEquals(ErrorMapper.GENERIC_MESSAGE, json(r).get("message").asText());
        assertFalse(r.body().contains("hunter2"));
        assertFalse(r.body().contains("at com."), "no stack trace");
    }

    @Test
    void stateNeverRevealsBelievedHazardsOrWhichTilesLie() throws Exception {
        when(runs.getRunState("run-1")).thenReturn(view(
                new TileDto(0, 0, "SPIKES", false, false),
                new TileDto(1, 0, "FLOOR", true, false),
                new TileDto(2, 0, "FLOOR", false, false)));

        JsonNode tiles = json(send("GET", RestRoutes.path(RestRoutes.RUN_STATE, "run-1"), null))
                .get("floor").get("tiles");

        assertEquals("FLOOR", tiles.get(0).get("visualType").asText(), "believed hazard sent as floor");
        for (JsonNode tile : tiles) {
            assertTrue(tile.get("shimmering").asBoolean(), "every unverified tile shimmers: " + tile);
        }
    }

    @Test
    void choosingARelicPassesItOnAndReturnsTheFilteredView() throws Exception {
        when(runs.chooseRelic("run-1", "IRON_PLATING")).thenReturn(view(new TileDto(0, 0, "SPIKES", false, false)));

        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_RELIC, "run-1") + "?type=iron_plating", null);

        assertEquals(200, r.statusCode());
        verify(runs).chooseRelic("run-1", "IRON_PLATING");
        assertEquals("FLOOR", json(r).get("floor").get("tiles").get(0).get("visualType").asText(), "still filtered");
    }

    @Test
    void choosingNoRelicIs400() throws Exception {
        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_RELIC, "run-1"), null);

        assertEquals(400, r.statusCode());
        verify(runs, never()).chooseRelic(any(), any());
    }

    @Test
    void endRunReturns204() throws Exception {
        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_END, "run-1") + "?completed=true", null);

        assertEquals(204, r.statusCode());
        verify(runs).endRun("run-1", true);
    }

    @Test
    void saveIs204() throws Exception {
        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_SAVE, "run-1"), null);

        assertEquals(204, r.statusCode());
        verify(runs).saveRun("run-1");
    }

    @Test
    void savingAGuestRunIs400WithTheReason() throws Exception {
        org.mockito.Mockito.doThrow(new ValidationException("Guest runs can't be saved. Make a profile to save your runs."))
                .when(runs).saveRun("run-1");

        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_SAVE, "run-1"), null);

        assertEquals(400, r.statusCode());
        assertTrue(json(r).get("message").asText().contains("Guest runs can't be saved"));
    }

    @Test
    void resumeIs201AndStillHidesBelievedHazards() throws Exception {
        when(runs.resumeRun("p1")).thenReturn(view(new TileDto(0, 0, "SPIKES", false, false)));

        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.PROFILE_RESUME, "p1"), null);

        assertEquals(201, r.statusCode());
        assertEquals("FLOOR", json(r).get("floor").get("tiles").get(0).get("visualType").asText());
    }

    @Test
    void resumeWithoutASaveIs404() throws Exception {
        when(runs.resumeRun("p1")).thenThrow(new ResourceNotFoundException("There's no saved run on this profile."));

        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.PROFILE_RESUME, "p1"), null);

        assertEquals(404, r.statusCode());
        assertEquals("There's no saved run on this profile.", json(r).get("message").asText());
    }

    @Test
    void damagedSaveIs409() throws Exception {
        when(runs.resumeRun("p1")).thenThrow(new SnapshotCorruptedException("This saved run is damaged and can't be loaded."));

        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.PROFILE_RESUME, "p1"), null);

        assertEquals(409, r.statusCode());
        assertEquals("This saved run is damaged and can't be loaded.", json(r).get("message").asText());
    }

    @Test
    void attackIsAccepted() throws Exception {
        when(runs.processCommand(eq("run-1"), any())).thenReturn(view());

        HttpResponse<String> r = send("POST", RestRoutes.path(RestRoutes.RUN_COMMAND, "run-1"),
                "{\"commandType\":\"attack\",\"targetX\":2,\"targetY\":1}");

        assertEquals(200, r.statusCode());
        ArgumentCaptor<CommandRequest> req = ArgumentCaptor.forClass(CommandRequest.class);
        verify(runs).processCommand(eq("run-1"), req.capture());
        assertEquals("ATTACK", req.getValue().getCommandType());
        assertEquals(2, req.getValue().getTargetX());
    }

    @Test
    void healthIsUp() throws Exception {
        assertEquals("UP", json(send("GET", RestRoutes.HEALTH, null)).get("status").asText());
    }
}
