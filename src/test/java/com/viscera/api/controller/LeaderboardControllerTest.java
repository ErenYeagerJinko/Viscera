package com.viscera.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.api.server.ApiServer;
import com.viscera.api.server.RestRoutes;
import com.viscera.exception.ValidationException;
import com.viscera.service.LeaderboardService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LeaderboardControllerTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private LeaderboardService leaderboard;
    private ApiServer server;
    private String base;

    @BeforeEach
    void start() {
        leaderboard = mock(LeaderboardService.class);
        server = new ApiServer(List.of(new LeaderboardController(leaderboard)));
        base = "http://127.0.0.1:" + server.start(0) + ApiServer.CONTEXT_PATH;
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void defaultLimitIsTen() throws Exception {
        when(leaderboard.getGlobalLeaderboard(10)).thenReturn(List.of(new LeaderboardEntryDto()));

        assertEquals(200, get(RestRoutes.LEADERBOARD).statusCode());
        verify(leaderboard).getGlobalLeaderboard(10);
    }

    @Test
    void customLimitIsPassedOn() throws Exception {
        when(leaderboard.getGlobalLeaderboard(25)).thenReturn(List.of());

        assertEquals(200, get(RestRoutes.LEADERBOARD + "?limit=25").statusCode());
        verify(leaderboard).getGlobalLeaderboard(25);
    }

    @Test
    void badLimitIs400() throws Exception {
        assertEquals(400, get(RestRoutes.LEADERBOARD + "?limit=abc").statusCode());
        assertEquals(400, get(RestRoutes.LEADERBOARD + "?limit=0").statusCode());
        assertEquals(400, get(RestRoutes.LEADERBOARD + "?limit=1000").statusCode());
        verify(leaderboard, never()).getGlobalLeaderboard(anyInt());
    }

    @Test
    void hostStatsComeFromAnalytics() throws Exception {
        when(leaderboard.getAnalytics()).thenReturn(Map.of("GUARD", 12));

        HttpResponse<String> r = get(RestRoutes.HOST_STATS);

        assertEquals(200, r.statusCode());
        assertEquals(12, new ObjectMapper().readTree(r.body()).get("GUARD").asInt());
    }

    @Test
    void limitParsing() throws Exception {
        assertEquals(10, LeaderboardController.limit(null));
        assertEquals(10, LeaderboardController.limit(" "));
        assertEquals(100, LeaderboardController.limit("100"));
        assertThrows(ValidationException.class, () -> LeaderboardController.limit("101"));
    }
}
