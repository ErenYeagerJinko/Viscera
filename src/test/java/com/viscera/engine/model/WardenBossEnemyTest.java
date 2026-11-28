package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WardenBossEnemyTest {

    @Test
    @DisplayName("Should initialize Warden boss with base stats and Phase 1")
    void testInitialization() {
        WardenBossEnemy warden = new WardenBossEnemy(new Position(10, 10));

        assertEquals("The Warden", warden.getName());
        assertEquals(120, warden.getMaxHp());
        assertEquals(120, warden.getCurrentHp());
        assertEquals(8, warden.getAttackPower());
        assertEquals(10, warden.getDetectionRadius());
        assertEquals(150, warden.getBudgetCost());
        assertEquals(1, warden.getCurrentPhase());
        assertFalse(warden.canSpawnAdds());
    }

    @Test
    @DisplayName("Should transition phases according to HP thresholds and buff power in Phase 3")
    void testPhaseTransitions() {
        WardenBossEnemy warden = new WardenBossEnemy(new Position(0, 0));

        // Damage to 81 HP -> still Phase 1
        warden.takeDamage(39);
        assertEquals(81, warden.getCurrentHp());
        assertEquals(1, warden.getCurrentPhase());
        assertEquals(8, warden.getAttackPower());

        // Damage to 80 HP -> Phase 2
        warden.takeDamage(1);
        assertEquals(80, warden.getCurrentHp());
        assertEquals(2, warden.getCurrentPhase());

        // Damage to 40 HP -> Phase 3 with frenzy power buff
        warden.takeDamage(40);
        assertEquals(40, warden.getCurrentHp());
        assertEquals(3, warden.getCurrentPhase());
        assertEquals(12, warden.getAttackPower()); // 8 + 4
    }

    @Test
    @DisplayName("Should handle add spawn timer countdown and reset")
    void testAddSpawnTimer() {
        WardenBossEnemy warden = new WardenBossEnemy(new Position(0, 0));

        for (int i = 0; i < WardenBossEnemy.ADD_SPAWN_INTERVAL; i++) {
            assertFalse(warden.canSpawnAdds());
            warden.decrementAddSpawnTimer();
        }

        assertTrue(warden.canSpawnAdds());
        warden.resetAddSpawnTimer();
        assertFalse(warden.canSpawnAdds());
        assertEquals(WardenBossEnemy.ADD_SPAWN_INTERVAL, warden.getTurnsUntilAddSpawn());
    }

    @Test
    @DisplayName("Should manage suppression zones")
    void testSuppressionZones() {
        WardenBossEnemy warden = new WardenBossEnemy(new Position(0, 0));
        Position p1 = new Position(5, 5);
        Position p2 = new Position(6, 6);

        warden.addSuppressionZone(p1);
        warden.addSuppressionZone(p2);
        List<Position> zones = warden.getSuppressionZones();

        assertEquals(2, zones.size());
        assertTrue(zones.contains(p1));
        assertTrue(zones.contains(p2));

        warden.clearSuppressionZones();
        assertTrue(warden.getSuppressionZones().isEmpty());
    }
}
