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

    private int width;
    private int height;
    private List<TileDto> tiles;

    public FloorDto() {
        this.tiles = new ArrayList<>();
    }

    public FloorDto(int width, int height, List<TileDto> tiles) {
        this.width = width;
        this.height = height;
        this.tiles = (tiles != null) ? new ArrayList<>(tiles) : new ArrayList<>();
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public List<TileDto> getTiles() {
        return tiles;
    }

    public void setTiles(List<TileDto> tiles) {
        this.tiles = (tiles != null) ? new ArrayList<>(tiles) : new ArrayList<>();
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
