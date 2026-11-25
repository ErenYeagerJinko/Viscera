package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Body of {@code POST /profiles}: creates a player profile.
 */
public class CreateProfileRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The player's name. */
    private String username;

    /**
     * Creates an empty request, for JSON reading.
     */
    public CreateProfileRequest() {
    }

    /**
     * Creates a request.
     *
     * @param username the profile name
     */
    public CreateProfileRequest(String username) {
        this.username = username;
    }

    /**
     * Gets the profile name.
     *
     * @return the name
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the profile name.
     *
     * @param username the name
     */
    public void setUsername(String username) {
        this.username = username;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof CreateProfileRequest that && Objects.equals(username, that.username));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(username);
    }

    @Override
    public String toString() {
        return "CreateProfileRequest{username='" + username + "'}";
    }
}
