package com.viscera.orm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * JPA entity representing an administrator authentication account per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code admin_account} table used by the REST server
 * to authenticate balance/content adjustment requests.</p>
 */
@Entity
@Table(name = "admin_account")
public class AdminAccountEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "admin_id", nullable = false, length = 64)
    private String adminId;

    @Column(name = "username", nullable = false, unique = true, length = 64)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 128)
    private String passwordHash;

    @Column(name = "salt", nullable = false, length = 64)
    private String salt;

    @Column(name = "last_login", length = 64)
    private String lastLogin;

    /**
     * Default constructor required by JPA specification.
     */
    public AdminAccountEntity() {
    }

    /**
     * Constructs an AdminAccountEntity with full credentials.
     *
     * @param adminId unique administrator identifier (UUID)
     * @param username unique login username
     * @param passwordHash cryptographic hash of the administrator password
     * @param salt unique per-account password salt
     * @param lastLogin ISO-8601 timestamp of last successful authentication
     */
    public AdminAccountEntity(String adminId, String username, String passwordHash, String salt, String lastLogin) {
        this.adminId = adminId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.lastLogin = lastLogin;
    }

    public String getAdminId() {
        return adminId;
    }

    public void setAdminId(String adminId) {
        this.adminId = adminId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public String getLastLogin() {
        return lastLogin;
    }

    public void setLastLogin(String lastLogin) {
        this.lastLogin = lastLogin;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AdminAccountEntity that = (AdminAccountEntity) o;
        return Objects.equals(adminId, that.adminId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(adminId);
    }

    @Override
    public String toString() {
        return "AdminAccountEntity{" +
                "adminId='" + adminId + '\'' +
                ", username='" + username + '\'' +
                ", lastLogin='" + lastLogin + '\'' +
                '}';
    }
}
