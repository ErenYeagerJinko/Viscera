package com.viscera.client.ui.state;

import com.viscera.api.dto.ProfileDto;
import com.viscera.client.api.ApiClient;
import com.viscera.client.ui.state.ProfileStore.Profile;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Where the profile screen gets its profiles: the game server when it is
 * running, otherwise the local {@link ProfileStore}. Every call is
 * asynchronous; a failure carries a message that can be shown to the player.
 */
public interface ProfileGateway {

    /**
     * All profiles.
     *
     * @return the profiles
     */
    CompletableFuture<List<Profile>> list();

    /**
     * Creates a profile.
     *
     * @param name the name typed by the player
     * @return the new profile
     */
    CompletableFuture<Profile> create(String name);

    /**
     * Renames a profile.
     *
     * @param id      profile id
     * @param newName the new name
     * @return the renamed profile
     */
    CompletableFuture<Profile> rename(String id, String newName);

    /**
     * Deletes a profile.
     *
     * @param id profile id
     * @return completes when deleted
     */
    CompletableFuture<Void> delete(String id);

    /**
     * Whether profiles can be renamed here.
     *
     * @return true if {@link #rename} is supported
     */
    boolean canRename();

    /**
     * Whether profiles come from the game server (and runs are recorded there).
     *
     * @return true for the server
     */
    boolean isServer();

    /**
     * Profiles kept on this computer only.
     *
     * @param store the local store
     * @return the gateway
     */
    static ProfileGateway local(ProfileStore store) {
        return new Local(store);
    }

    /**
     * Profiles on the game server.
     *
     * @param api client for the server
     * @return the gateway
     */
    static ProfileGateway server(ApiClient api) {
        return new Server(api);
    }

    /** Wraps the local store; errors become failed futures with the store's message. */
    final class Local implements ProfileGateway {
        private final ProfileStore store;

        private Local(ProfileStore store) {
            this.store = Objects.requireNonNull(store);
        }

        @Override
        public CompletableFuture<List<Profile>> list() {
            return CompletableFuture.completedFuture(store.list());
        }

        @Override
        public CompletableFuture<Profile> create(String name) {
            return done(store.create(name));
        }

        @Override
        public CompletableFuture<Profile> rename(String id, String newName) {
            return done(store.rename(id, newName));
        }

        @Override
        public CompletableFuture<Void> delete(String id) {
            store.delete(id);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public boolean canRename() {
            return true;
        }

        @Override
        public boolean isServer() {
            return false;
        }

        private static CompletableFuture<Profile> done(ProfileStore.Result result) {
            return result.ok() ? CompletableFuture.completedFuture(result.profile())
                    : CompletableFuture.failedFuture(new IllegalArgumentException(result.error()));
        }
    }

    /** Calls the profile routes of the game server. */
    final class Server implements ProfileGateway {
        private final ApiClient api;

        private Server(ApiClient api) {
            this.api = Objects.requireNonNull(api);
        }

        @Override
        public CompletableFuture<List<Profile>> list() {
            return api.listProfiles().thenApply(list -> list.stream().map(Server::toProfile).toList());
        }

        @Override
        public CompletableFuture<Profile> create(String name) {
            return api.createProfile(name == null ? "" : name.trim()).thenApply(Server::toProfile);
        }

        @Override
        public CompletableFuture<Profile> rename(String id, String newName) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Renaming profiles isn't available on the server yet."));
        }

        @Override
        public CompletableFuture<Void> delete(String id) {
            return api.deleteProfile(id);
        }

        @Override
        public boolean canRename() {
            return false;
        }

        @Override
        public boolean isServer() {
            return true;
        }

        static Profile toProfile(ProfileDto dto) {
            // run counts live on the leaderboard; the profile record doesn't carry them
            return new Profile(dto.getPlayerId(), dto.getUsername(), 0, 0,
                    dto.isHasSavedRun(), Math.max(1, dto.getHighestFloor()));
        }
    }
}
