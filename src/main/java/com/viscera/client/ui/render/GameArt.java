package com.viscera.client.ui.render;

import java.net.URL;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

/**
 * Static map artwork from the team's resource pack. Character crops trim idle-frame
 * padding so their silhouettes remain legible at the default tile size.
 */
public enum GameArt {
    /** The unpossessed parasite. */
    PARASITE("characters/parasite/idle/idle_00", 31, 87, 62, 37),
    /** Guard host. */
    GUARD("characters/hosts/guard/idle/idle_00", 6, 4, 91, 111),
    /** Bat host. */
    BAT("characters/hosts/bat/idle/idle_00", 30, 30, 82, 94),
    /** Scout host. */
    SCOUT("characters/hosts/scout/idle/idle_00", 30, 27, 49, 97),
    /** Medic host. */
    MEDIC("characters/hosts/medic/idle/idle_00", 10, 4, 73, 121),
    /** Crawler at rest. */
    CRAWLER("characters/enemies/crawler/idle/idle_00", 19, 54, 90, 62),
    /** Crawler winding up before an attack. */
    CRAWLER_TELEGRAPH("characters/enemies/crawler/telegraph/telegraph_05", 19, 30, 90, 94),
    /** Sentry at rest. */
    SENTRY("characters/enemies/sentry/idle/idle_00", 28, 23, 76, 93),
    /** Bomber at rest. */
    BOMBER("characters/enemies/bomber/idle/idle_00", 22, 38, 90, 82),
    /** Hunter at rest. */
    HUNTER("characters/enemies/hunter/idle/idle_00", 18, 30, 97, 90),
    /** Warden at rest. */
    WARDEN("characters/enemies/warden/idle/idle_00", 17, 24, 90, 89),
    /** A single damage burst from the team's effects pack. */
    HIT("effects/damage/damage_01"),
    /** Verified stone floor. */
    FLOOR("environment/tiles/floor/floor_01"),
    /** Brick wall. */
    WALL("environment/tiles/wall/wall_02"),
    /** Open exit arch. */
    EXIT("environment/tiles/entrance_exit/entrance_exit_01"),
    /** Verified spikes in the extended position. */
    SPIKES("environment/hazards/spikes/spikes_08"),
    /** Verified vent with a visible gas cloud. */
    POISON_VENT("environment/hazards/gas_vent/gas_vent_05"),
    /** Verified deep water. */
    DEEP_WATER("environment/tiles/water/water_tile/water_tile_00"),
    /** Question-mark diamond from the accessibility icon sheet. */
    CAUTION("hud-and-ui/hud-and-ui_colourblind-safe-icon-variants", 561, 49, 414, 414);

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
     * Loads one display frame. Keep the returned image for subsequent draws.
     *
     * @return the complete tile or cropped sprite
     * @throws IllegalStateException if the installed pack is missing or incompatible
     */
    public Image load() {
        URL url = GameArt.class.getResource(resource);
        if (url == null) {
            throw new IllegalStateException("Missing " + resource
                    + ". Extract the team asset pack into src/main/resources.");
        }
        Image image = new Image(url.toExternalForm());
        if (image.isError()) {
            throw new IllegalStateException("Could not read " + resource, image.getException());
        }
        Rectangle2D bounds = sourceBounds(image.getWidth(), image.getHeight());
        if (crop == null) {
            return image;
        }
        return new WritableImage(image.getPixelReader(), (int) bounds.getMinX(),
                (int) bounds.getMinY(), (int) bounds.getWidth(), (int) bounds.getHeight());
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
