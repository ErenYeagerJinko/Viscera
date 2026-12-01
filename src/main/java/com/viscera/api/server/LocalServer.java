package com.viscera.api.server;

import com.viscera.api.controller.AdminController;
import com.viscera.api.controller.AdminTokens;
import com.viscera.api.controller.LeaderboardController;
import com.viscera.api.controller.ProfileController;
import com.viscera.api.controller.RunController;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.repository.FallbackDaoSupport;
import com.viscera.service.AdminServiceImpl;
import com.viscera.service.LeaderboardService;
import com.viscera.service.ProfileService;
import com.viscera.service.LeaderboardServiceImpl;
import com.viscera.service.ProfileServiceImpl;
import com.viscera.service.RunServiceImpl;
import com.viscera.service.SaveGameServiceImpl;

import java.util.List;

/**
 * Builds the local game server with the real services. This is the one
 * place that picks the service implementations; controllers only see the
 * service interfaces.
 */
public final class LocalServer {

    private LocalServer() {
    }

    /**
     * Creates and starts the server on a free port of {@code 127.0.0.1}.
     *
     * @return the running server
     */
    public static ApiServer start() {
        prepareDatabase();
        ProfileDao profileDao = FallbackDaoSupport.createProfileDao();
        RunDao runDao = FallbackDaoSupport.createRunDao();
        SaveGameDao saveGameDao = FallbackDaoSupport.createSaveGameDao();

        LeaderboardService leaderboard = new LeaderboardServiceImpl(runDao);
        ProfileService profiles = new ProfileServiceImpl(profileDao);
        ApiServer server = new ApiServer(List.of(
                new RunController(new RunServiceImpl(profileDao, runDao, saveGameDao)),
                new ProfileController(profiles, leaderboard, new SaveGameServiceImpl(saveGameDao)),
                new LeaderboardController(leaderboard),
                new AdminController(
                        new AdminServiceImpl(FallbackDaoSupport.createAdminDao(), FallbackDaoSupport.createContentDao()),
                        profiles,
                        new AdminTokens())));
        server.start(0);
        return server;
    }

    /**
     * Creates or updates the database tables before any service uses them.
     * Safe to run on every start: scripts that were already applied are skipped.
     */
    private static void prepareDatabase() {
        try {
            new DatabaseMigrator().runMigrations();
        } catch (DatabaseException e) {
            throw new IllegalStateException("Couldn't prepare the game database.", e);
        }
    }
}
