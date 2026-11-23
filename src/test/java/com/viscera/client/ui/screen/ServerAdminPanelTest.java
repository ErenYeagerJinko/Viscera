package com.viscera.client.ui.screen;

import com.viscera.api.dto.ContentUpdateDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerAdminPanelTest {

    @Test
    void validRowPasses() {
        assertNull(ServerAdminPanel.validate("30", "5", "0.7", "0"));
        assertNull(ServerAdminPanel.validate(" 999 ", "99", "1", "999"));
    }

    @Test
    void eachFieldIsChecked() {
        assertTrue(ServerAdminPanel.validate("-1", "5", "0.7", "0").startsWith("Base life"));
        assertTrue(ServerAdminPanel.validate("abc", "5", "0.7", "0").contains("whole number"));
        assertTrue(ServerAdminPanel.validate("30", "100", "0.7", "0").startsWith("Cooldown"));
        assertTrue(ServerAdminPanel.validate("30", "5", "1.5", "0").startsWith("Accuracy"));
        assertTrue(ServerAdminPanel.validate("30", "5", "x", "0").startsWith("Accuracy"));
        assertTrue(ServerAdminPanel.validate("30", "5", "0.7", "1000").startsWith("Cost"));
    }

    @Test
    void parseBuildsTheUpdate() {
        ContentUpdateDto dto = ServerAdminPanel.parse("GUARD", " 35", "4 ", "0.65", "10");

        assertEquals("GUARD", dto.getName());
        assertEquals(35, dto.getBaseHp());
        assertEquals(4, dto.getCooldown());
        assertEquals(0.65, dto.getAccuracy());
        assertEquals(10, dto.getCost());
    }
}
