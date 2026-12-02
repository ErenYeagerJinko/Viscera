package com.viscera.client.ui;

import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Resolves bundled client assets from the classpath first and falls back to
 * relative filesystem paths (such as {@code src/main/resources/...} or
 * {@code resources/...}) when running outside a resource-packaged launch.
 */
public final class ResourceLoader {

    private static final Path[] RELATIVE_ROOTS = {
            Path.of("src", "main", "resources"),
            Path.of("resources"),
            Path.of("")
    };

    private ResourceLoader() {
    }

    /**
     * Resolves a resource path using classpath lookup with relative filesystem fallback.
     *
     * @param context class whose classloader/package context is queried first
     * @param path    resource path (with or without leading {@code /})
     * @return the resolved URL, or {@code null} if not found
     */
    public static URL url(Class<?> context, String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String normalized = path.startsWith("/") ? path : "/" + path;
        String relative = normalized.substring(1);

        Class<?> anchor = context != null ? context : ResourceLoader.class;
        URL found = anchor.getResource(normalized);
        if (found != null) {
            return found;
        }

        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader != null) {
            found = loader.getResource(relative);
            if (found != null) {
                return found;
            }
        }

        for (Path root : RELATIVE_ROOTS) {
            Path candidate = root.resolve(relative);
            if (Files.isRegularFile(candidate)) {
                try {
                    return candidate.toUri().toURL();
                } catch (MalformedURLException ignored) {
                    // Continue checking remaining roots.
                }
            }
        }
        return null;
    }
}
