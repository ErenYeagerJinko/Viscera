package com.viscera.snapshot;

import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import com.viscera.exception.SnapshotCorruptedException;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Floors are stored as Tile[][], so 2D arrays of game classes must load, and nothing else may slip in with them. */
class SnapshotFilterArrayTest {

    private final SnapshotSerializer serializer = new SnapshotSerializer();

    @Test
    void twoDimensionalArraysOfGameClassesLoad() throws Exception {
        Tile[][] grid = new Tile[2][3];
        grid[1][2] = new Tile(new Position(2, 1), TileType.WALL);

        Tile[][] back = serializer.deserialize(serializer.serialize(grid), Tile[][].class);

        assertEquals(TileType.WALL, back[1][2].getActualType());
    }

    @Test
    void twoDimensionalArraysOfOtherClassesAreStillRejected() throws Exception {
        File[][] files = {{new File("x")}};
        ArrayList<Object> holder = new ArrayList<>();
        holder.add(files);

        byte[] data = serializer.serialize(holder);

        assertThrows(SnapshotCorruptedException.class, () -> serializer.deserialize(data, ArrayList.class));
    }
}
