package com.viscera.service;

import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.SettingsDto;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ProfileNotFoundException;
import com.viscera.exception.ValidationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Standard implementation of {@link ProfileService} delegating to {@link ProfileDao}
 * with input validation and domain exception translation per GDD §8.6 and plan.md §2.4.2.
 */
public class ProfileServiceImpl implements ProfileService {

    private final ProfileDao profileDao;

    /**
     * Default constructor initializing with default JDBC DAO implementation.
     */
    public ProfileServiceImpl() {
        this(new ProfileDaoJdbcImpl());
    }

    /**
     * Dependency injection constructor for testing with mock or alternate DAOs.
     *
     * @param profileDao DAO instance for profile operations
     */
    public ProfileServiceImpl(ProfileDao profileDao) {
        this.profileDao = Objects.requireNonNull(profileDao, "profileDao must not be null");
    }

    @Override
    public ProfileDto createProfile(String username) throws ValidationException, DatabaseException {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username cannot be null or empty");
        }
        String cleanUsername = username.trim();
        if (cleanUsername.length() < 3 || cleanUsername.length() > 30) {
            throw new ValidationException("Username must be between 3 and 30 characters in length");
        }

        Optional<PlayerDto> existing = profileDao.findByUsername(cleanUsername);
        if (existing.isPresent()) {
            throw new ValidationException("Username '" + cleanUsername + "' is already taken");
        }

        String playerId = UUID.randomUUID().toString();
        String createdAt = Instant.now().toString();

        PlayerDto newPlayer = new PlayerDto(
                playerId,
                cleanUsername,
                createdAt,
                80,
                "{}",
                false,
                false
        );

        profileDao.insert(newPlayer);

        return toDto(newPlayer);
    }

    @Override
    public ProfileDto getProfile(String playerId) throws ProfileNotFoundException, ValidationException, DatabaseException {
        validatePlayerId(playerId);

        Optional<PlayerDto> playerOpt = profileDao.findById(playerId.trim());
        if (playerOpt.isEmpty()) {
            throw new ProfileNotFoundException("Player profile not found for id: " + playerId);
        }

        return toDto(playerOpt.get());
    }

    @Override
    public void updateSettings(String playerId, SettingsDto settings)
            throws ProfileNotFoundException, ValidationException, DatabaseException {
        validatePlayerId(playerId);
        if (settings == null) {
            throw new ValidationException("Settings cannot be null");
        }
        if (settings.getVolume() < 0 || settings.getVolume() > 100) {
            throw new ValidationException("Volume must be between 0 and 100");
        }

        Optional<PlayerDto> playerOpt = profileDao.findById(playerId.trim());
        if (playerOpt.isEmpty()) {
            throw new ProfileNotFoundException("Player profile not found for id: " + playerId);
        }

        PlayerDto player = playerOpt.get();
        player.setVolume(settings.getVolume());
        player.setKeyBindingsJson(settings.getKeyBindingsJson());
        player.setColorblindMode(settings.isColorblindMode());
        player.setReducedMotion(settings.isReducedMotion());

        profileDao.update(player);
    }

    @Override
    public void deleteProfile(String playerId)
            throws ProfileNotFoundException, ValidationException, DatabaseException {
        validatePlayerId(playerId);

        Optional<PlayerDto> playerOpt = profileDao.findById(playerId.trim());
        if (playerOpt.isEmpty()) {
            throw new ProfileNotFoundException("Player profile not found for id: " + playerId);
        }

        profileDao.delete(playerId.trim());
    }

    @Override
    public List<ProfileDto> getAllProfiles() throws DatabaseException {
        List<PlayerDto> players = profileDao.findAll();
        List<ProfileDto> dtoList = new ArrayList<>();
        for (PlayerDto player : players) {
            dtoList.add(toDto(player));
        }
        return dtoList;
    }

    private void validatePlayerId(String playerId) throws ValidationException {
        if (playerId == null || playerId.trim().isEmpty()) {
            throw new ValidationException("Player ID cannot be null or empty");
        }
    }

    private ProfileDto toDto(PlayerDto entity) {
        return new ProfileDto(
                entity.getPlayerId(),
                entity.getUsername(),
                entity.getCreatedAt(),
                entity.getVolume(),
                entity.getKeyBindingsJson(),
                entity.isColorblindMode(),
                entity.isReducedMotion()
        );
    }
}
