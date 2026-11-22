package com.viscera.client;

/**
 * Plain main class that starts {@link VisceraApplication}.
 *
 * <p>Java refuses to start a class that extends {@code Application} directly
 * when JavaFX is on the classpath instead of the module path. Going through
 * this class avoids that, so the game can be run from the IDE or a jar.</p>
 */
public final class Launcher {

    private Launcher() {
    }

    /**
     * Starts the game.
     *
     * @param args command line arguments, passed on to JavaFX
     */
    public static void main(String[] args) {
        VisceraApplication.main(args);
    }
}
