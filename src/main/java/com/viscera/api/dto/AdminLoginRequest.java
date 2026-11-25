package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;

/**
 * Body of {@code POST /admin/login}.
 */
public class AdminLoginRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The player's name. */
    private String username;
    /** The password. */
    private String password;

    /**
     * Creates an empty request, for JSON reading.
     */
    public AdminLoginRequest() {
    }

    /**
     * Creates a request.
     *
     * @param username admin user name
     * @param password admin password
     */
    public AdminLoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }

    /**
     * Gets the user name.
     *
     * @return the user name
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the user name.
     *
     * @param username the user name
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Gets the password.
     *
     * @return the password
     */
    public String getPassword() {
        return password;
    }

    /**
     * Sets the password.
     *
     * @param password the password
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * Describes the request without the password, so it never ends up in a log.
     *
     * @return a description
     */
    @Override
    public String toString() {
        return "AdminLoginRequest{username='" + username + "', password=***}";
    }
}
