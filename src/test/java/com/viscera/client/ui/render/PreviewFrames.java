package com.viscera.client.ui.render;

import java.net.URL;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

/** Additional frames selected from the local pack for the encounter review. */
final class PreviewFrames {
    private static final Map<String, Image> TILES = new HashMap<>();
    private static final Map<String, Image> SPRITES = new HashMap<>();
    private static final String TILE_DIR = "environment/tiles/";

    private PreviewFrames() {
    }

    static Image terrain(String family, int frame) {
        return image(TILE_DIR + family + "/" + family + "_" + twoDigits(frame));
    }

    static Image water(String family, int frame) {
        return image(TILE_DIR + "water/" + family + "/" + family + "_" + twoDigits(frame));
    }

    static Image effect(String family, int frame) {
        return image("effects/" + family + "/" + family + "_" + twoDigits(frame));
    }

    static Image enemy(GameArt enemy, int phase, Map<GameArt, Image> images) {
        if (phase == 0) {
            return images.get(enemy);
        }
        if (phase == 1 && enemy == GameArt.CRAWLER) {
            return images.get(GameArt.CRAWLER_TELEGRAPH);
        }
        String action = phase == 1 ? "telegraph" : enemy == GameArt.WARDEN ? "attack" : "move_attack";
        int frame = phase == 1 ? 5 : switch (enemy) {
            case BOMBER -> 3;         // The fuse throws sparks just before detonation.
            case SENTRY, HUNTER -> 6; // Muzzle flash and overhead slash, respectively.
            case CRAWLER, WARDEN -> 5;
            default -> throw new IllegalArgumentException("Expected an enemy: " + enemy);
        };
        String name = enemy.name().toLowerCase(Locale.ROOT);
        String path = "characters/enemies/" + name + "/" + action + "/" + action + "_" + twoDigits(frame);
        return SPRITES.computeIfAbsent(path, key -> trim(image(key)));
    }

    private static String twoDigits(int frame) {
        return frame < 10 ? "0" + frame : Integer.toString(frame);
    }

    private static Image image(String path) {
        return TILES.computeIfAbsent(path, key -> {
            URL resource = PreviewFrames.class.getResource("/" + key + ".png");
            if (resource == null) {
                throw new IllegalStateException("Missing " + key + ".png. Extract the team pack into src/main/resources.");
            }
            Image frame = new Image(resource.toExternalForm());
            if (frame.isError()) {
                throw new IllegalStateException("Could not read " + key + ".png", frame.getException());
            }
            return frame;
        });
    }

    private static Image trim(Image image) {
        PixelReader pixels = image.getPixelReader();
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int left = width;
        int top = height;
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((pixels.getArgb(x, y) >>> 24) != 0) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left) {
            throw new IllegalStateException("Empty sprite frame in the team pack.");
        }
        return new WritableImage(pixels, left, top, right - left + 1, bottom - top + 1);
    }
}
