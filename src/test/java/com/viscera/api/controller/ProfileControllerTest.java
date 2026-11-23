package com.viscera.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.SettingsDto;
import com.viscera.api.server.ApiServer;
import com.viscera.api.server.RestRoutes;
import com.viscera.exception.ProfileNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.service.LeaderboardService;
import com.viscera.service.ProfileService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfileControllerTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newHttpClient();
    private ProfileService profiles;
    private LeaderboardService leaderboard;
    private ApiServer server;
    private String base;

    private static ProfileDto profile(String id, String name) {
        ProfileDto p = new ProfileDto();
        p.setPlayerId(id);
        p.setUsername(name);
        p.setVolume(70);
        p.setReducedMotion(true);
        return p;
    }

    @BeforeEach
    void start() {
        profiles = mock(ProfileService.class);
        leaderboard = mock(LeaderboardService.class);
        server = new ApiServer(List.of(new ProfileController(profiles, leaderboard)));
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
    void listsProfiles() throws Exception {
        when(profiles.getAllProfiles()).thenReturn(List.of(profile("p1", "Eren"), profile("p2", "Mikasa")));

        JsonNode list = json(send("GET", RestRoutes.PROFILES, null));

        assertEquals(2, list.size());
        assertEquals("Eren", list.get(0).get("username").asText());
    }

    @Test
    void createReturns201AndTrimsTheName() throws Exception {
        when(profiles.createProfile("Levi")).thenReturn(profile("p3", "Levi"));

        HttpResponse<String> r = send("POST", RestRoutes.PROFILES, "{\"username\":\"  Levi \"}");

        assertEquals(201, r.statusCode());
        assertEquals("p3", json(r).get("playerId").asText());
    }

    @Test
    void blankNameIs400WithoutCallingTheService() throws Exception {
        assertEquals(400, send("POST", RestRoutes.PROFILES, "{\"username\":\"  \"}").statusCode());
        verify(profiles, never()).createProfile(anyString());
    }

    @Test
    void serviceValidationMessageReachesThePlayer() throws Exception {
        when(profiles.createProfile("Eren")).thenThrow(new ValidationException("Username 'Eren' is already taken"));

        HttpResponse<String> r = send("POST", RestRoutes.PROFILES, "{\"username\":\"Eren\"}");

        assertEquals(400, r.statusCode());
        assertEquals("Username 'Eren' is already taken", json(r).get("message").asText());
    }

    @Test
    void missingProfileIs404() throws Exception {
        when(profiles.getProfile("x")).thenThrow(new ProfileNotFoundException("Player profile not found for id: x"));

        assertEquals(404, send("GET", RestRoutes.path(RestRoutes.PROFILE, "x"), null).statusCode());
    }

    @Test
    void deleteReturns204() throws Exception {
        assertEquals(204, send("DELETE", RestRoutes.path(RestRoutes.PROFILE, "p1"), null).statusCode());
        verify(profiles).deleteProfile("p1");
    }

    @Test
    void deletingMissingProfileIs404() throws Exception {
        doThrow(new ProfileNotFoundException("gone")).when(profiles).deleteProfile("p9");

        assertEquals(404, send("DELETE", RestRoutes.path(RestRoutes.PROFILE, "p9"), null).statusCode());
    }

    @Test
    void settingsComeFromTheProfile() throws Exception {
        when(profiles.getProfile("p1")).thenReturn(profile("p1", "Eren"));

        JsonNode s = json(send("GET", RestRoutes.path(RestRoutes.PROFILE_SETTINGS, "p1"), null));

        assertEquals(70, s.get("volume").asInt());
        assertEquals(true, s.get("reducedMotion").asBoolean());
    }

    @Test
    void settingsAreSaved() throws Exception {
        HttpResponse<String> r = send("PUT", RestRoutes.path(RestRoutes.PROFILE_SETTINGS, "p1"),
                "{\"volume\":40,\"keyBindingsJson\":\"{}\",\"colorblindMode\":true,\"reducedMotion\":false}");

        assertEquals(200, r.statusCode());
        ArgumentCaptor<SettingsDto> saved = ArgumentCaptor.forClass(SettingsDto.class);
        verify(profiles).updateSettings(eq("p1"), saved.capture());
        assertEquals(40, saved.getValue().getVolume());
        assertEquals(true, saved.getValue().isColorblindMode());
    }

    @Test
    void historyComesFromTheLeaderboardService() throws Exception {
        LeaderboardEntryDto run = new LeaderboardEntryDto();
        run.setRunId("run-1");
        run.setTotalScore(640);
        when(leaderboard.getPlayerHistory("p1")).thenReturn(List.of(run));

        JsonNode history = json(send("GET", RestRoutes.path(RestRoutes.PROFILE_HISTORY, "p1"), null));

        assertEquals(1, history.size());
        assertEquals(640, history.get(0).get("totalScore").asInt());
        verify(profiles, never()).getProfile(any());
    }
}
