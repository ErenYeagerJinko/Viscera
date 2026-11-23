package com.viscera.client.api;

import com.viscera.api.controller.LeaderboardController;
import com.viscera.api.controller.ProfileController;
import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.api.dto.ProfileDto;
import com.viscera.api.server.ApiServer;
import com.viscera.client.ui.state.ProfileGateway;
import com.viscera.client.ui.state.ProfileStore.Profile;
import com.viscera.exception.ValidationException;
import com.viscera.service.LeaderboardService;
import com.viscera.service.ProfileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The real client against a real server with mocked services: checks both sides agree on the JSON. */
class ApiClientProfilesTest {

    private ProfileService profiles;
    private LeaderboardService leaderboard;
    private ApiServer server;
    private ApiClient api;

    private static ProfileDto profile(String id, String name) {
        ProfileDto p = new ProfileDto();
        p.setPlayerId(id);
        p.setUsername(name);
        return p;
    }

    @BeforeEach
    void start() {
        profiles = mock(ProfileService.class);
        leaderboard = mock(LeaderboardService.class);
        server = new ApiServer(List.of(new ProfileController(profiles, leaderboard),
                new LeaderboardController(leaderboard)));
        api = new ApiClient("http://127.0.0.1:" + server.start(0) + ApiServer.CONTEXT_PATH, Runnable::run);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void gatewayListsAndCreatesServerProfiles() throws Exception {
        when(profiles.getAllProfiles()).thenReturn(List.of(profile("p1", "Eren")));
        when(profiles.createProfile("Levi")).thenReturn(profile("p2", "Levi"));
        ProfileGateway gateway = ProfileGateway.server(api);

        List<Profile> list = gateway.list().get(10, TimeUnit.SECONDS);
        Profile created = gateway.create(" Levi ").get(10, TimeUnit.SECONDS);

        assertEquals("Eren", list.get(0).name());
        assertEquals("p1", list.get(0).id());
        assertEquals("p2", created.id());
        assertTrue(gateway.isServer());
        assertFalse(gateway.canRename());
    }

    @Test
    void serverValidationMessageReachesTheClient() throws Exception {
        when(profiles.createProfile("ab")).thenThrow(
                new ValidationException("Username must be between 3 and 30 characters in length"));

        ExecutionException e = assertThrows(ExecutionException.class,
                () -> api.createProfile("ab").get(10, TimeUnit.SECONDS));

        assertEquals("Username must be between 3 and 30 characters in length",
                ApiExceptionHandler.friendlyMessage(e));
    }

    @Test
    void deleteReachesTheService() throws Exception {
        ProfileGateway.server(api).delete("p1").get(10, TimeUnit.SECONDS);

        verify(profiles).deleteProfile("p1");
    }

    @Test
    void leaderboardHistoryAndStatsDeserialise() throws Exception {
        LeaderboardEntryDto run = new LeaderboardEntryDto();
        run.setUsername("Mikasa");
        run.setTotalScore(3385);
        run.setFloorsCleared(6);
        when(leaderboard.getGlobalLeaderboard(10)).thenReturn(List.of(run));
        when(leaderboard.getPlayerHistory("p1")).thenReturn(List.of(run));
        when(leaderboard.getAnalytics()).thenReturn(Map.of("totalPossessions", 3,
                "hosts", Map.of("GUARD", Map.of("totalPossessions", 3))));

        assertEquals(3385, api.leaderboard(10).get(10, TimeUnit.SECONDS).get(0).getTotalScore());
        assertEquals("Mikasa", api.history("p1").get(10, TimeUnit.SECONDS).get(0).getUsername());
        assertInstanceOf(Map.class, api.hostStats().get(10, TimeUnit.SECONDS).get("hosts"));
    }

    @Test
    void renameOnTheServerSaysItIsNotAvailable() {
        ExecutionException e = assertThrows(ExecutionException.class,
                () -> ProfileGateway.server(api).rename("p1", "X").get(10, TimeUnit.SECONDS));

        assertTrue(e.getCause().getMessage().contains("isn't available"));
    }
}
