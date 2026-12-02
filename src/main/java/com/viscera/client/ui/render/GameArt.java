package com.viscera.client.ui.render;

import com.viscera.client.ui.ResourceLoader;
import java.net.URL;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

/**
 * Static map artwork from the team's resource pack.
 */
public enum GameArt {
    /** The unpossessed parasite. */
    PARASITE("character/parasite/idle/idle_01"),
    /** Guard host. */
    GUARD("character/hosts/guard/idle/idle_01"),
    /** Bat host. */
    BAT("character/hosts/bat/idle/idle_01"),
    /** Scout host. */
    SCOUT("character/hosts/scout/idle/idle_01"),
    /** Medic host. */
    MEDIC("character/hosts/medic/idle/idle_01"),
    /** Diver host. */
    DIVER("character/hosts/diver/idle/idle_01"),
    /** Ghost host. */
    GHOST("character/hosts/ghost/idle/idle_01"),
    /** Miner host. */
    MINER("character/hosts/miner/idle/idle_01"),
    /** Crawler at rest. */
    CRAWLER("character/enemies/crawler/idle/idle_01"),
    /** Crawler winding up before an attack. */
    CRAWLER_TELEGRAPH("character/enemies/crawler/attack/attack_04"),
    /** Sentry at rest. */
    SENTRY("character/enemies/sentry/idle/idle_01"),
    /** Bomber at rest. */
    BOMBER("character/enemies/bomber/idle/idle_01"),
    /** Hunter at rest. */
    HUNTER("character/enemies/hunter/idle/idle_01"),
    /** Leech at rest. */
    LEECH("character/enemies/leech/idle/idle_01"),
    /** Spitter at rest. */
    SPITTER("character/enemies/spitter/idle/idle_01"),
    /** Tank at rest. */
    TANK("character/enemies/tank/idle/idle_01"),
    /** Warden at rest. */
    WARDEN("character/enemies/boss_warden/idle/idle_01"),
    /** A single damage burst from the team's effects pack. */
    HIT("effects/take_damage/take_damage_01"),
    /** Default floor tile. */
    FLOOR("environment/tiles/hospital/tile_01"),
    /** Default wall tile. */
    WALL("environment/tiles/hospital/doors/pillar_01"),
    /** Default exit arch. */
    EXIT("environment/tiles/hospital/doors/door_01"),
    /** Spikes in extended position. */
    SPIKES("environment/hazards/spikes/spikes_08"),
    /** Vent with visible gas cloud. */
    POISON_VENT("environment/hazards/poison_gas_vent/poison_gas_vent_05"),
    /** Deep water hazard. */
    DEEP_WATER("environment/hazards/water/hospital/water_hazard_01"),
    /** Unidentified hazard marker. */
    CAUTION("effects/caught_lies/caught_lies_01");

    private final String resource;
    private final Rectangle2D crop;

    GameArt(String path) {
        this(path, null);
    }

    GameArt(String path, int x, int y, int width, int height) {
        this(path, new Rectangle2D(x, y, width, height));
    }

    GameArt(String path, Rectangle2D crop) {
        resource = "/" + path + ".png";
        this.crop = crop;
    }

    /**
     * Loads one display frame, trimming transparent padding on character sprites.
     *
     * @return the complete tile or cropped sprite
     * @throws IllegalStateException if the installed pack is missing or incompatible
     */
    public Image load() {
        URL url = ResourceLoader.url(GameArt.class, resource);
        if (url == null) {
            throw new IllegalStateException("Missing " + resource
                    + ". Extract the team asset pack into src/main/resources.");
        }
        Image image = new Image(url.toExternalForm());
        if (image.isError()) {
            throw new IllegalStateException("Could not read " + resource, image.getException());
        }
        if (crop != null) {
            Rectangle2D bounds = sourceBounds(image.getWidth(), image.getHeight());
            return new WritableImage(image.getPixelReader(), (int) bounds.getMinX(),
                    (int) bounds.getMinY(), (int) bounds.getWidth(), (int) bounds.getHeight());
        }
        if (resource.startsWith("/character/")) {
            return trimTransparent(image);
        }
        return image;
    }

    /**
     * Loads a themed tile or water hazard image for the given floor theme
     * (hospital, factory, forest, monster_home, boss_floor, ruins).
     */
    public static Image loadThemed(String theme, String relativePath) {
        String safeTheme = (theme == null || theme.isBlank()) ? "hospital" : theme;
        String path = "/" + relativePath.replace("{theme}", safeTheme) + ".png";
        URL url = ResourceLoader.url(GameArt.class, path);
        if (url == null) {
            url = ResourceLoader.url(GameArt.class, "/" + relativePath.replace("{theme}", "hospital") + ".png");
        }
        if (url == null) {
            return FLOOR.load();
        }
        Image img = new Image(url.toExternalForm());
        return img.isError() ? FLOOR.load() : img;
    }

    private static Image trimTransparent(Image image) {
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        PixelReader reader = image.getPixelReader();
        if (reader == null || w <= 0 || h <= 0) {
            return image;
        }
        int[] box = CharacterFrames.opaqueBounds(w, h, (x, y) -> reader.getArgb(x, y) >>> 24);
        if (box == null) {
            return image;
        }
        return new WritableImage(reader, box[0], box[1], box[2], box[3]);
    }

    String resourcePath() {
        return resource;
    }

    Rectangle2D sourceBounds(double width, double height) {
        if (crop == null) {
            return new Rectangle2D(0, 0, width, height);
        }
        if (crop.getMaxX() > width || crop.getMaxY() > height) {
            throw new IllegalStateException("Sprite crop exceeds the dimensions of " + resource);
        }
        return crop;
    }
}
