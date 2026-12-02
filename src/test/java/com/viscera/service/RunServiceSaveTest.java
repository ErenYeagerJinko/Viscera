package com.viscera.service;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.EntityDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.SnapshotCorruptedException;
import com.viscera.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Save and quit, then resume (GDD: profiles can save a run, guests can't). */
class RunServiceSaveTest {

    private static final String PLAYER = "player-save-1";

    private RunServiceImpl runService;
    private SaveGameDao saves;

    @BeforeEach
    void setUp() throws Exception {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        new DatabaseMigrator(ConnectionPool.getDataSource()).runMigrations();
        ProfileDaoJdbcImpl profiles = new ProfileDaoJdbcImpl(ConnectionPool.getDataSource());
        saves = new SaveGameDaoJdbcImpl(ConnectionPool.getDataSource());
        runService = new RunServiceImpl(profiles, new RunDaoJdbcImpl(ConnectionPool.getDataSource()), saves);
        profiles.insert(new PlayerDto(PLAYER, "Saver", Instant.now().toString()));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    private String playedRun() throws Exception {
        String id = runService.startNewRun(new CreateRunRequest(0x5EEDL, PLAYER, "GUARD", false)).getRunId();
        runService.processCommand(id, new CommandRequest("MOVE", "RIGHT"));
        runService.processCommand(id, new CommandRequest("SKIP"));
        return id;
    }

    private static String tiles(RunResponse r) {
        return r.getFloor().getTiles().stream()
                .map(t -> t.getX() + "," + t.getY() + "," + t.getVisualType() + "," + t.isVerified())
                .collect(Collectors.joining(";"));
    }

    private static String entities(RunResponse r) {
        return r.getVisibleEntities().stream()
                .map(e -> e.getId() + "@" + e.getX() + "," + e.getY() + " hp" + e.getHp())
                .sorted().collect(Collectors.joining(";"));
    }

    @Test
    void resumedRunCarriesOnExactlyWhereItWasSaved() throws Exception {
        String id = playedRun();
        RunResponse before = runService.getRunState(id);

        runService.saveRun(id);
        RunResponse after = runService.resumeRun(PLAYER);

        assertNotEquals(id, after.getRunId(), "a resumed run gets a new id");
        assertEquals(before.getFloorNumber(), after.getFloorNumber());
        assertEquals(before.getTurnCount(), after.getTurnCount());
        assertEquals(before.getTrustScore(), after.getTrustScore());
        assertEquals(before.getRecallsRemaining(), after.getRecallsRemaining());
        assertEquals(before.getParTurns(), after.getParTurns());
        assertEquals(entities(before), entities(after), "everyone is where they were, with the same life");
        assertEquals(tiles(before), tiles(after), "the host's beliefs and what was verified are kept");
        assertEquals(0f, after.getPreviewTimeLeft(), "resuming doesn't give a free preview");
    }

    @Test
    void saveAndQuitClosesTheRunSoEndingItCannotWipeTheSave() throws Exception {
        String id = playedRun();

        runService.saveRun(id);

        assertFalse(runService.hasActiveRun(id));
        assertThrows(RunNotFoundException.class, () -> runService.endRun(id, false));
        assertTrue(saves.hasActiveSave(PLAYER));
    }

    @Test
    void resumedRunCanBePlayedAndFinished() throws Exception {
        String id = playedRun();
        runService.saveRun(id);
        RunResponse resumed = runService.resumeRun(PLAYER);

        RunResponse next = runService.processCommand(resumed.getRunId(), new CommandRequest("SKIP"));

        assertEquals(resumed.getTurnCount() + 1, next.getTurnCount());
        assertDoesNotThrow(() -> runService.endRun(resumed.getRunId(), false));
    }

    @Test
    void savedRunRemainsResumableAfterResumeAndDeath() throws Exception {
        runService.saveRun(playedRun());
        RunResponse resumed = runService.resumeRun(PLAYER);

        assertTrue(saves.hasActiveSave(PLAYER));
        runService.endRun(resumed.getRunId(), false);
        assertTrue(saves.hasActiveSave(PLAYER));

        RunResponse resumedAgain = runService.resumeRun(PLAYER);
        assertTrue(resumedAgain.getRunId() != null && !resumedAgain.getRunId().isBlank());

        runService.endRun(resumedAgain.getRunId(), true);
        assertFalse(saves.hasActiveSave(PLAYER));
    }

    @Test
    void savingAgainReplacesTheOldSave() throws Exception {
        runService.saveRun(playedRun());
        RunResponse secondResp = runService.startNewRun(new CreateRunRequest(0xBEEFL, PLAYER, "BAT", false));
        String second = secondResp.getRunId();
        EntityDto host = secondResp.getVisibleEntities().stream().filter(e -> e.getId().startsWith("host_")).findFirst().orElseThrow();
        EntityDto parasite = secondResp.getVisibleEntities().stream().filter(e -> e.getId().startsWith("parasite_")).findFirst().orElseThrow();
        int dx = host.getX() - parasite.getX();
        int dy = host.getY() - parasite.getY();
        String dir = dx == 1 ? "RIGHT" : dx == -1 ? "LEFT" : dy == 1 ? "DOWN" : "UP";
        runService.processCommand(second, new CommandRequest("MOVE", dir));
        runService.saveRun(second);

        RunResponse resumed = runService.resumeRun(PLAYER);

        List<EntityDto> hosts = resumed.getVisibleEntities().stream()
                .filter(e -> e.getId().equals(resumed.getPossessedHostId())).toList();
        assertEquals(1, hosts.size());
        assertTrue(String.valueOf(hosts.get(0).getType()).toUpperCase().contains("BAT"),
                "the newer run (Bat) is the one kept");
    }

    @Test
    void guestRunsCannotBeSaved() throws Exception {
        String id = runService.startNewRun(new CreateRunRequest(1L, null, "GUARD", true)).getRunId();

        ValidationException e = assertThrows(ValidationException.class, () -> runService.saveRun(id));
        assertTrue(e.getMessage().contains("Guest"));
        assertTrue(runService.hasActiveRun(id), "the guest can keep playing");
    }

    @Test
    void resumingWithoutASaveIsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> runService.resumeRun(PLAYER));
        assertThrows(ValidationException.class, () -> runService.resumeRun(" "));
    }

    @Test
    void savingAnUnknownRunIsNotFound() {
        assertThrows(RunNotFoundException.class, () -> runService.saveRun("missing"));
    }

    @Test
    void aTamperedSaveIsRefusedWithAFriendlyMessage() throws Exception {
        runService.saveRun(playedRun());
        byte[] data = saves.loadSnapshot(PLAYER).orElseThrow();
        data[data.length - 10] ^= 0x55; // flip some bits in the payload
        saves.saveSnapshot(PLAYER, data, 1);

        SnapshotCorruptedException e = assertThrows(SnapshotCorruptedException.class,
                () -> runService.resumeRun(PLAYER));
        assertEquals("This saved run is damaged and can't be loaded.", e.getMessage());
    }

    @Test
    void verifiedTilesStayVerifiedAfterResume() throws Exception {
        String id = playedRun();
        long verifiedBefore = runService.getRunState(id).getFloor().getTiles().stream().filter(TileDto::isVerified).count();
        runService.saveRun(id);

        long verifiedAfter = runService.resumeRun(PLAYER).getFloor().getTiles().stream()
                .filter(TileDto::isVerified).count();

        assertEquals(verifiedBefore, verifiedAfter);
    }
}
