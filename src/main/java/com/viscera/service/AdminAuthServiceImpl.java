package com.viscera.service;

import com.viscera.dal.dao.AdminDao;
import com.viscera.dal.dao.AdminDaoJdbcImpl;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.AdminAccountEntity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementation of {@link AdminAuthService} providing secure salted SHA-256
 * hashing, timing-attack-resistant verification, and login audit tracking per GDD §8.7.
 */
public class AdminAuthServiceImpl implements AdminAuthService {

    private final AdminDao adminDao;
    private final SecureRandom secureRandom;

    /**
     * Default constructor initializing with default JDBC DAO.
     */
    public AdminAuthServiceImpl() {
        this(new AdminDaoJdbcImpl());
    }

    /**
     * Dependency injection constructor for testing with mock or alternate DAOs.
     *
     * @param adminDao DAO instance for administrator accounts
     */
    public AdminAuthServiceImpl(AdminDao adminDao) {
        this.adminDao = Objects.requireNonNull(adminDao, "adminDao must not be null");
        this.secureRandom = new SecureRandom();
    }

    @Override
    public boolean authenticate(String username, String password)
            throws AuthenticationException, ValidationException, DatabaseException {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username cannot be null or empty");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password cannot be null or empty");
        }

        Optional<AdminAccountEntity> adminOpt = adminDao.findByUsername(username.trim());
        if (adminOpt.isEmpty()) {
            throw new AuthenticationException("Invalid administrator credentials");
        }

        AdminAccountEntity admin = adminOpt.get();
        String computedHashWithSalt = hashPassword(password, admin.getSalt());
        String legacyDirectHash = hashString(password);

        boolean matchesSalted = MessageDigest.isEqual(
                computedHashWithSalt.getBytes(StandardCharsets.UTF_8),
                admin.getPasswordHash().getBytes(StandardCharsets.UTF_8)
        );

        boolean matchesLegacy = MessageDigest.isEqual(
                legacyDirectHash.getBytes(StandardCharsets.UTF_8),
                admin.getPasswordHash().getBytes(StandardCharsets.UTF_8)
        );

        if (!matchesSalted && !matchesLegacy) {
            throw new AuthenticationException("Invalid administrator credentials");
        }

        adminDao.updateLastLogin(admin.getAdminId(), Instant.now().toString());
        return true;
    }

    @Override
    public void registerAdmin(String username, String password)
            throws ValidationException, DatabaseException {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username cannot be null or empty");
        }
        String cleanUsername = username.trim();
        if (cleanUsername.length() < 3 || cleanUsername.length() > 30) {
            throw new ValidationException("Username must be between 3 and 30 characters");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters in length");
        }

        Optional<AdminAccountEntity> existing = adminDao.findByUsername(cleanUsername);
        if (existing.isPresent()) {
            throw new ValidationException("Administrator username '" + cleanUsername + "' is already registered");
        }

        String adminId = UUID.randomUUID().toString();
        String salt = generateRandomSalt();
        String passwordHash = hashPassword(password, salt);

        AdminAccountEntity newAdmin = new AdminAccountEntity(
                adminId,
                cleanUsername,
                passwordHash,
                salt,
                null
        );

        adminDao.insertAdmin(newAdmin);
    }

    /**
     * Generates a cryptographically strong 16-byte random hex salt.
     *
     * @return 32-character hexadecimal string
     */
    public String generateRandomSalt() {
        byte[] saltBytes = new byte[16];
        secureRandom.nextBytes(saltBytes);
        return bytesToHex(saltBytes);
    }

    /**
     * Computes the SHA-256 cryptographic digest of a password combined with a salt.
     *
     * @param password raw password
     * @param salt     per-account salt string
     * @return 64-character hexadecimal SHA-256 digest
     */
    public String hashPassword(String password, String salt) {
        String salted = password + ":" + (salt != null ? salt : "");
        return hashString(salted);
    }

    private String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(encodedhash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private String bytesToHex(byte[] hash) {
        StringBuilder hexString = new StringBuilder(2 * hash.length);
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
