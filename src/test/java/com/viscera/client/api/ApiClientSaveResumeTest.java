package com.viscera.client.api;

import com.viscera.api.controller.ProfileController;
import com.viscera.api.controller.RunController;
import com.viscera.api.dto.FloorDto;
import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import com.viscera.api.server.ApiServer;
import com.viscera.client.ui.state.ProfileGateway;
import com.viscera.client.ui.state.ProfileStore.Profile;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.service.LeaderboardService;
import com.viscera.service.ProfileService;
import com.viscera.service.RunService;
import com.viscera.service.SaveGameService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Save and quit, the Resume button's flag and resuming, from the client through the real routes. */
class ApiClientSaveResumeTest {

    private RunService runs;
    private ProfileService profiles;
    private SaveGameService saves;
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
        runs = mock(RunService.class);
        profiles = mock(ProfileService.class);
        saves = mock(SaveGameService.class);
        server = new ApiServer(List.of(new RunController(runs),
                new ProfileController(profiles, mock(LeaderboardService.class), saves)));
        api = new ApiClient("http://127.0.0.1:" + server.start(0) + ApiServer.CONTEXT_PATH, Runnable::run);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void saveReachesTheService() throws Exception {
        api.saveRun("run-1").get(10, TimeUnit.SECONDS);

        verify(runs).saveRun("run-1");
    }

    @Test
    void guestSaveRefusalIsShownToThePlayer() throws Exception {
        doThrow(new ValidationException("Guest runs can't be saved. Make a profile to save your runs."))
                .when(runs).saveRun("run-1");

        ExecutionException e = assertThrows(ExecutionException.class, () -> api.saveRun("run-1").get(10, TimeUnit.SECONDS));

        assertEquals("Guest runs can't be saved. Make a profile to save your runs.",
                ApiExceptionHandler.friendlyMessage(e));
    }

    @Test
    void resumeReturnsTheRunWithItsSeed() throws Exception {
        RunResponse view = new RunResponse("run-2", 3, 1, 0f, 80, 12, new FloorDto(1, 1,
                List.of(new TileDto(0, 0, "FLOOR", false, true))), List.of(), List.of("Run resumed on floor 3."), false, false);
        view.setSeed(0x5EEDL);
        when(runs.resumeRun("p1")).thenReturn(view);

        RunResponse back = api.resumeRun("p1").get(10, TimeUnit.SECONDS);

        assertEquals("run-2", back.getRunId());
        assertEquals(3, back.getFloorNumber());
        assertEquals(0x5EEDL, back.getSeed());
    }

    @Test
    void resumingWithoutASaveSaysSo() throws Exception {
        when(runs.resumeRun("p1")).thenThrow(new ResourceNotFoundException("There's no saved run on this profile."));

        ExecutionException e = assertThrows(ExecutionException.class, () -> api.resumeRun("p1").get(10, TimeUnit.SECONDS));

        assertInstanceOf(ApiException.class, ApiExceptionHandler.unwrap(e));
        assertEquals("There's no saved run on this profile.", ApiExceptionHandler.friendlyMessage(e));
    }

    @Test
    void profilesSayWhichOnesCanResume() throws Exception {
        when(profiles.getAllProfiles()).thenReturn(List.of(profile("p1", "Eren"), profile("p2", "Mikasa")));
        when(saves.hasActiveSave("p1")).thenReturn(true);
        when(saves.hasActiveSave("p2")).thenReturn(false);

        List<Profile> list = ProfileGateway.server(api).list().get(10, TimeUnit.SECONDS);

        assertTrue(list.get(0).hasSavedRun(), "Eren has a saved run, so Resume is offered");
        assertFalse(list.get(1).hasSavedRun());
    }
}
