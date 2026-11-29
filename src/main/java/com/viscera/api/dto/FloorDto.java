package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Data Transfer Object representing floor grid geometry and tiles
 * per GDD §8.6 and plan.md §3.1.3.
 */
public class FloorDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Width in tiles. */
    private int width;
    /** Height in tiles. */
    private int height;
    /** Visual tile theme (hospital, factory, forest, monster_home, boss_floor, ruins). */
    private String theme;
    /** The tiles. */
    private List<TileDto> tiles;

    /**
     * Creates an empty FloorDto, for JSON.
     */
    public FloorDto() {
        this.tiles = new ArrayList<>();
    }

    /**
     * Creates a FloorDto.
     *
     * @param width width in tiles
     * @param height height in tiles
     * @param tiles the tiles
     */
    public FloorDto(int width, int height, List<TileDto> tiles) {
        this.width = width;
        this.height = height;
        this.tiles = (tiles != null) ? new ArrayList<>(tiles) : new ArrayList<>();
    }

    /**
     * Width in tiles.
     *
     * @return width in tiles
     */
    public int getWidth() {
        return width;
    }

    /**
     * Sets width in tiles.
     *
     * @param width width in tiles
     */
    public void setWidth(int width) {
        this.width = width;
    }

    /**
     * Height in tiles.
     *
     * @return height in tiles
     */
    public int getHeight() {
        return height;
    }

    /**
     * Sets height in tiles.
     *
     * @param height height in tiles
     */
    public void setHeight(int height) {
        this.height = height;
    }

    /**
     * The tiles.
     *
     * @return the tiles
     */
    public List<TileDto> getTiles() {
        return tiles;
    }

    /**
     * Sets the tiles.
     *
     * @param tiles the tiles
     */
    public void setTiles(List<TileDto> tiles) {
        this.tiles = (tiles != null) ? new ArrayList<>(tiles) : new ArrayList<>();
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FloorDto floorDto = (FloorDto) o;
        return width == floorDto.width &&
                height == floorDto.height &&
                Objects.equals(tiles, floorDto.tiles);
    }

    @Override
    public int hashCode() {
        return Objects.hash(width, height, tiles);
    }

    @Override
    public String toString() {
        return "FloorDto{" +
                "width=" + width +
                ", height=" + height +
                ", tilesCount=" + (tiles != null ? tiles.size() : 0) +
                '}';
    }
}
