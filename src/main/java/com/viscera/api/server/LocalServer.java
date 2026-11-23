package com.viscera.api.server;

import com.viscera.api.controller.RunController;
import com.viscera.service.RunServiceImpl;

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
        ApiServer server = new ApiServer(List.of(new RunController(new RunServiceImpl())));
        server.start(0);
        return server;
    }
}
