package com.viscera.client.ui.state;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminToolsTest {

    /** Clock the test can move forward. */
    private static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-11-22T12:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void loginWithDevAccount() {
        AdminSession session = new AdminSession();

        assertNull(session.login("admin", "admin".toCharArray()));
        assertTrue(session.isLoggedIn());
        session.logout();
        assertFalse(session.isLoggedIn());
    }

    @Test
    void wrongOrEmptyLoginIsRejected() {
        AdminSession session = new AdminSession();

        assertEquals("Wrong username or password.", session.login("admin", "nope".toCharArray()));
        assertEquals("Enter a username and password.", session.login("", new char[0]));
        assertFalse(session.isLoggedIn());
    }

    @Test
    void passwordArrayIsCleared() {
        char[] typed = "admin".toCharArray();

        new AdminSession().login("admin", typed);

        assertEquals("\0\0\0\0\0", new String(typed));
    }

    @Test
    void lockedAfterFiveWrongTriesThenUnlocks() {
        TestClock clock = new TestClock();
        AdminSession session = new AdminSession(clock);
        for (int i = 0; i < AdminSession.MAX_ATTEMPTS; i++) {
            session.login("admin", "wrong".toCharArray());
        }

        String locked = session.login("admin", "admin".toCharArray());
        assertTrue(locked.startsWith("Too many wrong tries"), locked);
        assertFalse(session.isLoggedIn(), "even the right password is refused while locked");

        clock.now = clock.now.plus(AdminSession.LOCKOUT).plus(Duration.ofSeconds(1));
        assertNull(session.login("admin", "admin".toCharArray()));
    }

    @Test
    void contentSavesOnlyWhenEverythingIsValid() {
        ContentValues values = new ContentValues();

        Map<String, String> errors = values.update(Map.of("guard.hp", "45", "bat.hp", "0", "scout.drain", "x"));

        assertEquals(2, errors.size());
        assertEquals(30, values.get("guard.hp"), "nothing saved when any value is wrong");
        assertTrue(errors.get("bat.hp").contains("between 1 and 100"));
        assertTrue(errors.get("scout.drain").contains("whole number"));

        assertTrue(values.update(Map.of("guard.hp", " 45 ")).isEmpty());
        assertEquals(45, values.get("guard.hp"));
        values.resetToDefaults();
        assertEquals(30, values.get("guard.hp"));
    }

    @Test
    void defaultsAreTheGddValues() {
        ContentValues values = new ContentValues();

        assertEquals(30, values.get("guard.hp"));
        assertEquals(60, values.get("warden.hp"));
        assertEquals(6, values.get("medic.mendCooldown"));
        assertEquals(5, values.get("hostless.turns"));
        for (ContentValues.Entry e : ContentValues.entries()) {
            assertTrue(e.defaultValue() >= e.min() && e.defaultValue() <= e.max(), e.key());
        }
    }

    @Test
    void resetRecordsKeepsTheProfile() {
        ProfileStore store = new ProfileStore();
        String id = store.create("Hange").profile().id();

        assertTrue(store.resetRecords(id));
        assertEquals("Hange", store.find(id).orElseThrow().name());
        assertEquals(0, store.find(id).orElseThrow().bestScore());
        assertFalse(store.resetRecords("missing"));
    }

    @Test
    void runsCanBeDeleted() {
        int before = RunRecords.runs().size();
        RunRecords.RunRecord first = RunRecords.runs().get(0);

        assertTrue(RunRecords.deleteRun(first));
        assertEquals(before - 1, RunRecords.runs().size());
        assertFalse(RunRecords.deleteRun(first));
    }
}
