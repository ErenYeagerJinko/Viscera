package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;

/**
 * Returned by a successful admin login. The client sends the token back in
 * the {@code Authorization: Bearer <token>} header.
 */
public class AdminTokenDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The admin token. */
    private String token;
    /** When the token expires, in milliseconds since the epoch. */
    private long expiresAt;

    /**
     * Creates an empty token, for JSON reading.
     */
    public AdminTokenDto() {
    }

    /**
     * Creates a token.
     *
     * @param token     session token
     * @param expiresAt expiry time in epoch milliseconds
     */
    public AdminTokenDto(String token, long expiresAt) {
        this.token = token;
        this.expiresAt = expiresAt;
    }

    /**
     * Gets the session token.
     *
     * @return the token
     */
    public String getToken() {
        return token;
    }

    /**
     * Sets the session token.
     *
     * @param token the token
     */
    public void setToken(String token) {
        this.token = token;
    }

    /**
     * Gets the expiry time.
     *
     * @return epoch milliseconds
     */
    public long getExpiresAt() {
        return expiresAt;
    }

    /**
     * Sets the expiry time.
     *
     * @param expiresAt epoch milliseconds
     */
    public void setExpiresAt(long expiresAt) {
        this.expiresAt = expiresAt;
    }
}
