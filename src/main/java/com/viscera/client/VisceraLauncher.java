package com.viscera.client;

/**
 * Non-Application launcher entry point for packaged desktop installers (jpackage),
 * allowing JavaFX to initialize cleanly from the classpath on Windows, Linux, and macOS.
 */
public final class VisceraLauncher {

    private VisceraLauncher() {
    }

    public static void main(String[] args) {
        VisceraApplication.main(args);
    }
}
