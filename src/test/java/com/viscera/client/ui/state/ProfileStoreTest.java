package com.viscera.client.ui.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileStoreTest {

    @Test
    void createTrimsAndLists() {
        ProfileStore store = new ProfileStore();

        ProfileStore.Result result = store.create("  Levi ");

        assertTrue(result.ok());
        assertEquals("Levi", result.profile().name());
        assertEquals(1, store.list().size());
        assertEquals(0, result.profile().runsPlayed());
    }

    @Test
    void namesAreValidated() {
        ProfileStore store = new ProfileStore();

        assertFalse(store.create("").ok());
        assertFalse(store.create("   ").ok());
        assertFalse(store.create("a".repeat(21)).ok());
        assertFalse(store.create("bad!name").ok());
        assertTrue(store.create("a".repeat(20)).ok());
        assertTrue(store.create("Hange_Zoe-2").ok());
    }

    @Test
    void namesAreUniqueIgnoringCase() {
        ProfileStore store = new ProfileStore();
        store.create("Levi");

        ProfileStore.Result again = store.create("LEVI");

        assertFalse(again.ok());
        assertTrue(again.error().contains("already exists"));
    }

    @Test
    void renameKeepsStatsAndAllowsSameNameDifferentCase() {
        ProfileStore store = ProfileStore.shared();
        ProfileStore fresh = new ProfileStore();
        String id = fresh.create("Erwin").profile().id();

        assertTrue(fresh.rename(id, "ERWIN").ok(), "renaming to its own name in other case is fine");
        assertEquals("ERWIN", fresh.find(id).orElseThrow().name());
        assertFalse(fresh.rename("missing", "X").ok());
        assertFalse(store.list().isEmpty(), "shared store has sample profiles");
    }

    @Test
    void renameCannotTakeAnotherProfilesName() {
        ProfileStore store = new ProfileStore();
        store.create("Levi");
        String id = store.create("Erwin").profile().id();

        assertFalse(store.rename(id, "levi").ok());
    }

    @Test
    void deleteAndClearSavedRun() {
        ProfileStore store = new ProfileStore();
        String id = store.create("Sasha").profile().id();

        store.clearSavedRun(id);
        assertFalse(store.find(id).orElseThrow().hasSavedRun());
        assertTrue(store.delete(id));
        assertFalse(store.delete(id));
        assertTrue(store.find(id).isEmpty());
    }

    @Test
    void sortsByBestScore() {
        ProfileStore samples = ProfileStore.shared();

        long previous = Long.MAX_VALUE;
        for (ProfileStore.Profile p : samples.byBestScore()) {
            assertTrue(p.bestScore() <= previous);
            previous = p.bestScore();
        }
    }
}
