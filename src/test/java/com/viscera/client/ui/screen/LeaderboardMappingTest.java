package com.viscera.client.ui.screen;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.client.ui.state.ProfileGateway;
import com.viscera.client.ui.state.ProfileStore;
import com.viscera.client.ui.state.RunRecords.RunRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeaderboardMappingTest {

    @Test
    void entryBecomesARecord() {
        LeaderboardEntryDto e = new LeaderboardEntryDto();
        e.setUsername("Armin");
        e.setTotalScore(610);
        e.setSeed(9001L);
        e.setFloorsCleared(1);

        RunRecord r = LeaderboardScreen.toRecord(e);

        assertEquals("Armin", r.profileName());
        assertEquals(610, r.score());
        assertEquals(9001L, r.seed());
    }

    @Test
    void entryWithoutNameIsAGuest() {
        assertEquals("Guest", LeaderboardScreen.toRecord(new LeaderboardEntryDto()).profileName());
    }

    @Test
    void hostStatsBecomeRows() {
        Map<String, Object> stats = Map.of("totalPossessions", 5, "hosts", Map.of(
                "GUARD", Map.of("totalPossessions", 4, "avgTurnsHeld", 12.5, "totalEjections", 1,
                        "pickRatePercentage", 80.0)));

        List<LeaderboardScreen.HostRow> rows = LeaderboardScreen.hostRows(stats);

        assertEquals(1, rows.size());
        assertEquals("GUARD", rows.get(0).host());
        assertEquals(List.of("4", "12.5", "1", "80.0%"), rows.get(0).values());
    }

    @Test
    void missingStatsGiveNoRows() {
        assertTrue(LeaderboardScreen.hostRows(null).isEmpty());
        assertTrue(LeaderboardScreen.hostRows(Map.of("totalPossessions", 0)).isEmpty());
    }

    @Test
    void localGatewayUsesTheStoreAndReportsErrors() throws Exception {
        ProfileGateway local = ProfileGateway.local(new ProfileStore());

        assertEquals("Hange", local.create("Hange").get(1, TimeUnit.SECONDS).name());
        ExecutionException e = assertThrows(ExecutionException.class, () -> local.create("hange").get(1,
                TimeUnit.SECONDS));
        assertTrue(e.getCause().getMessage().contains("already exists"));
        assertTrue(local.canRename());
    }
}
