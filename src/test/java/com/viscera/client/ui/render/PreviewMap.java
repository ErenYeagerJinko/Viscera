package com.viscera.client.ui.render;

import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

/** A fixed encounter for inspecting the artwork and its overlays at different scales. */
final class PreviewMap {
    private static final int TILE = 32;
    private static final String[] ROOM = {
        "   ######       ",
        "  ##....###     ",
        " ##...?...######",
        " #..##........X#",
        " #..........#..#",
        " #.~~~...^..#..#",
        " #.~~~.##..v...#",
        " ##....####...##",
        "  ######  ##### "
    };
    private static final int HOST_X = 7;
    private static final int FIGHT_Y = 4;
    private static final Color TARGET = Color.web("#ff8565");
    private static final Color SELECTION = Color.web("#94f2d5");
    private static final DropShadow SPRITE_OUTLINE = new DropShadow(2, Color.web("#d5d5bb", 0.90));
    private static final int[][] SCONCES = {{4, 3}, {10, 2}, {13, 2}};

    private PreviewMap() {
    }

    static Canvas draw(Map<GameArt, Image> images, GameArt selected, GameArt host, GameArt enemy,
                       boolean highContrast, int tileSize, int phase, Consumer<GameArt> onSelect) {
        if (phase < 0 || phase > 2) {
            throw new IllegalArgumentException("Unknown attack phase: " + phase);
        }
        int enemyX = enemy == GameArt.SENTRY || enemy == GameArt.WARDEN ? HOST_X + 3 : HOST_X + 1;
        Canvas canvas = new Canvas(ROOM[0].length() * tileSize, ROOM.length * tileSize);
        String action = switch (phase) {
            case 0 -> " stands ready opposite the ";
            case 1 -> " telegraphs an attack on the ";
            default -> " strikes the ";
        };
        canvas.setAccessibleText(enemy.name().toLowerCase(Locale.ROOT) + action + host.name().toLowerCase(Locale.ROOT)
                + ". A question mark marks an unverified tile.");
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.scale(tileSize / (double) TILE, tileSize / (double) TILE);
        gc.setImageSmoothing(false);
        gc.setFill(Color.web("#0b0a0f"));
        gc.fillRect(0, 0, ROOM[0].length() * TILE, ROOM.length * TILE);
        for (int y = 0; y < ROOM.length; y++) {
            for (int x = 0; x < ROOM[y].length(); x++) {
                drawTerrain(gc, images, x, y, highContrast);
            }
        }
        if (!highContrast) {
            drawWater(gc);
            lightRoom(gc);
            gc.setFill(new RadialGradient(0, 0, 8 * TILE, 4.6 * TILE, 8.5 * TILE, false,
                    CycleMethod.NO_CYCLE, new Stop(0, Color.TRANSPARENT),
                    new Stop(0.60, Color.web("#15101a", 0.17)), new Stop(1, Color.web("#08070c", 0.68))));
            gc.fillRect(0, 0, ROOM[0].length() * TILE, ROOM.length * TILE);
        }
        int selectedX = -1;
        int selectedY = -1;
        for (int y = 0; y < ROOM.length; y++) {
            for (int x = 0; x < ROOM[y].length(); x++) {
                GameArt feature = featureAt(x, y, host, enemy, enemyX);
                if (feature != null) {
                    drawFeature(gc, images, feature, enemy, phase, x, y, highContrast);
                    if (feature == selected && selectedX < 0) {
                        selectedX = x;
                        selectedY = y;
                    }
                }
            }
        }
        if (enemy == GameArt.WARDEN && highContrast) {
            // The boss room's exit remains barred during the encounter.
            gc.setStroke(highContrast ? Color.WHITE : Color.SILVER);
            gc.setLineWidth(1.8);
            for (int i = 1; i <= 3; i++) {
                double x = 14 * TILE + 6 + 5 * i;
                gc.strokeLine(x, 3 * TILE + 10, x, 4 * TILE - 5);
            }
        }
        if (phase == 1) {
            drawAttack(gc, enemy, enemyX, highContrast);
        } else if (phase == 2) {
            drawImpact(gc, enemy, enemyX, highContrast);
        }
        if (selectedX >= 0) {
            double w = selected == GameArt.DEEP_WATER ? 3 * TILE : TILE;
            double h = selected == GameArt.DEEP_WATER ? 2 * TILE : TILE;
            corners(gc, selectedX * TILE + 1, selectedY * TILE + 1, w - 2, h - 2,
                    highContrast ? Color.WHITE : SELECTION);
        }
        canvas.setOnMouseMoved(e -> canvas.setCursor(featureAt((int) (e.getX() / tileSize),
                (int) (e.getY() / tileSize), host, enemy, enemyX) == null ? Cursor.DEFAULT : Cursor.HAND));
        canvas.setOnMouseClicked(e -> {
            GameArt art = featureAt((int) (e.getX() / tileSize), (int) (e.getY() / tileSize), host, enemy, enemyX);
            if (art != null) {
                onSelect.accept(art);
            }
        });
        return canvas;
    }

    private static void drawTerrain(GraphicsContext gc, Map<GameArt, Image> images, int x, int y, boolean contrast) {
        char tile = ROOM[y].charAt(x);
        if (tile == ' ') {
            return;
        }
        boolean wall = tile == '#';
        int left = x * TILE;
        int top = y * TILE;
        if (contrast) {
            gc.setFill(wall ? Color.web("#343238") : Color.BLACK);
            gc.fillRect(left, top, TILE, TILE);
            gc.setStroke(wall ? Color.LIGHTGRAY : Color.web("#28262d"));
            gc.strokeRect(left + 0.5, top + 0.5, TILE - 1, TILE - 1);
            if (wall) {
                gc.strokeLine(left + 5, top + TILE - 6, left + TILE - 6, top + 5);
            }
            return;
        }
        int variant = Math.floorMod(x * 7 + y * 13, 5);
        Image image;
        if (wall) {
            // Wet masonry in the lower hall; cross-bracing around the exit gallery.
            if (x >= 12 && (y == 2 || y == 7)) {
                image = PreviewFrames.terrain("wall", x % 3 == 0 ? 6 : 3);
            } else if (y >= 5 && x <= 7) {
                image = PreviewFrames.terrain("wall", 3 + variant % 3);
            } else {
                image = variant == 0 ? PreviewFrames.terrain("wall", 1) : images.get(GameArt.WALL);
            }
        } else if (y == FIGHT_Y || y == FIGHT_Y - 1 && x > 7) {
            image = PreviewFrames.terrain("floor", variant == 1 ? 3 : 2);
        } else if (y >= 5 && x <= 7) {
            image = PreviewFrames.terrain("floor", 4 + variant % 4);
        } else {
            image = variant < 2 ? PreviewFrames.terrain("floor", 4 + variant) : images.get(GameArt.FLOOR);
        }
        // Sample inside the artwork's frame so repeated tiles form one stone surface.
        gc.drawImage(image, 5, 4, image.getWidth() - 10, image.getHeight() - 9, left, top, TILE, TILE);
        gc.setFill(wall ? Color.web("#282033", 0.23) : Color.web("#241927", 0.53));
        gc.fillRect(left, top, TILE, TILE);
        if (!wall && y > 0 && ROOM[y - 1].charAt(x) == '#') {
            gc.setFill(Color.web("#140e19", 0.43));
            gc.fillRect(left, top, TILE, 5);
        }
        if (wall && y + 1 < ROOM.length && ".?~^vX".indexOf(ROOM[y + 1].charAt(x)) >= 0) {
            gc.setFill(Color.web("#c8ac94", 0.66));
            gc.fillRect(left, top + TILE - 2, TILE, 1);
        }
    }

    private static void drawWater(GraphicsContext gc) {
        // Each map tile has four smaller terrain samples, including a shoreline at its exposed edge.
        int cell = TILE / 2;
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 6; x++) {
                boolean side = x == 0 || x == 5;
                boolean end = y == 0 || y == 3;
                gc.save();
                gc.translate(3 * TILE + cell * x, 5 * TILE + cell * y);
                if (x == 5) {
                    gc.translate(cell, 0);
                    gc.scale(-1, 1);
                }
                Image part = end ? PreviewFrames.water(y == 0 ? "edge_top" : "edge_bottom", y == 0 ? 0 : 2)
                        : PreviewFrames.water("water_tile", (x + y) % 6);
                gc.drawImage(part, 5, 3, part.getWidth() - 10, part.getHeight() - 6, 0, 0, cell, cell);
                if (side) {
                    // Join matching banks diagonally at the four corners.
                    if (end) {
                        gc.beginPath();
                        gc.moveTo(0, 0);
                        gc.lineTo(0, cell);
                        gc.lineTo(cell, y == 0 ? cell : 0);
                        gc.closePath();
                        gc.clip();
                    }
                    Image bank = PreviewFrames.water("edge_left", 0);
                    gc.drawImage(bank, 5, 3, bank.getWidth() - 10, bank.getHeight() - 6, 0, 0, cell, cell);
                }
                gc.restore();
            }
        }
    }

    private static void lightRoom(GraphicsContext gc) {
        gc.save();
        // Clip the light to known terrain. Outside the viewed area stays dark.
        gc.beginPath();
        for (int y = 0; y < ROOM.length; y++) {
            for (int x = 0; x < ROOM[y].length(); x++) {
                if (ROOM[y].charAt(x) != ' ') {
                    gc.rect(x * TILE, y * TILE, TILE, TILE);
                }
            }
        }
        gc.clip();
        pool(gc, 4.5 * TILE, 5.8 * TILE, 2.7 * TILE, Color.web("#608dac", 0.16));
        for (int[] sconce : SCONCES) {
            double x = (sconce[0] + 0.5) * TILE;
            double y = (sconce[1] + 0.6) * TILE;
            pool(gc, x, y, TILE * 2.3, Color.web("#ee9754", 0.31));
            gc.setFill(Color.web("#211721"));
            gc.fillRect(x - 3, y - 1, 6, 10);
            gc.setFill(Color.web("#8b6755"));
            gc.fillRect(x - 3, y + 2, 6, 2);
            gc.fillRect(x - 2, y + 7, 4, 1);
            gc.drawImage(PreviewFrames.effect("flare", 0), 22, 20, 37, 37, x - 5, y - 7, 10, 10);
        }
        gc.restore();
    }

    private static void pool(GraphicsContext gc, double x, double y, double radius, Color tint) {
        gc.setFill(new RadialGradient(0, 0, x, y, radius, false, CycleMethod.NO_CYCLE,
                new Stop(0, tint), new Stop(1, tint.deriveColor(0, 1, 1, 0))));
        gc.fillOval(x - radius, y - radius, radius * 2, radius * 2);
    }

    private static GameArt featureAt(int x, int y, GameArt host, GameArt enemy, int enemyX) {
        if (y < 0 || y >= ROOM.length || x < 0 || x >= ROOM[y].length()) {
            return null;
        }
        if (y == FIGHT_Y && x == HOST_X) {
            return host;
        }
        if (y == FIGHT_Y && x == enemyX) {
            return enemy;
        }
        return switch (ROOM[y].charAt(x)) {
            case '~' -> GameArt.DEEP_WATER;
            case '^' -> GameArt.SPIKES;
            case 'v' -> GameArt.POISON_VENT;
            case '?' -> GameArt.CAUTION;
            case 'X' -> GameArt.EXIT;
            default -> null;
        };
    }

    private static void drawFeature(GraphicsContext gc, Map<GameArt, Image> images,
                                    GameArt art, GameArt enemy, int phase, int x, int y, boolean contrast) {
        int left = x * TILE;
        int top = y * TILE;
        if (contrast) {
            MapGlyph.valueOf(art.name()).draw(gc, left, top, TILE);
            return;
        }
        Image image = art == enemy ? PreviewFrames.enemy(enemy, phase, images) : images.get(art);
        switch (art) {
            case DEEP_WATER -> { /* Shoreline and water were laid down with the terrain. */ }
            case EXIT -> gc.drawImage(enemy == GameArt.WARDEN ? PreviewFrames.terrain("entrance_exit", 2) : image,
                    left, top, TILE, TILE);
            case SPIKES, POISON_VENT -> gc.drawImage(image, left, top, TILE, TILE);
            default -> {
                double size = art == GameArt.CAUTION ? 21 : 28;
                double scale = size / Math.max(image.getWidth(), image.getHeight());
                double w = image.getWidth() * scale;
                double h = image.getHeight() * scale;
                gc.save();
                gc.translate(left + TILE / 2.0, top + TILE / 2.0);
                if (art == enemy) {
                    gc.scale(-1, 1);
                }
                gc.setEffect(SPRITE_OUTLINE);
                gc.drawImage(image, -w / 2, -h / 2, w, h);
                gc.restore();
            }
        }
    }

    private static void drawImpact(GraphicsContext gc, GameArt enemy, int enemyX, boolean contrast) {
        double x = (HOST_X + 0.78) * TILE;
        double y = (FIGHT_Y + 0.48) * TILE;
        if (contrast) {
            gc.setStroke(Color.YELLOW);
            gc.setLineWidth(2.2);
            gc.strokePolygon(new double[] {x-10,x-2,x+1,x+4,x+11,x+7,x+10,x+3,x,x-3,x-11,x-7},
                    new double[] {y-8,y-5,y-14,y-5,y-8,y,y+8,y+5,y+13,y+5,y+8,y}, 12);
        } else {
            gc.drawImage(PreviewFrames.effect("damage", 1), x - 10, y - 10, 20, 20);
        }
        if (enemy == GameArt.BOMBER) {
            if (contrast) {
                gc.setStroke(Color.YELLOW);
                gc.strokeOval((enemyX - 1) * TILE, (FIGHT_Y - 1) * TILE, 3 * TILE, 3 * TILE);
            } else {
                gc.drawImage(PreviewFrames.effect("bomber_explosion", 1),
                        (enemyX - 0.3) * TILE, (FIGHT_Y - 0.4) * TILE, 1.6 * TILE, 1.6 * TILE);
            }
        } else if (enemyX > HOST_X + 1) {
            gc.setStroke(contrast ? Color.YELLOW : Color.web("#ffe2a4"));
            gc.setLineWidth(2);
            gc.strokeLine(x + 8, y, enemyX * TILE + 4, y);
        }
    }

    private static void drawAttack(GraphicsContext gc, GameArt enemy, int enemyX, boolean contrast) {
        Color ink = contrast ? Color.YELLOW : TARGET;
        int left = HOST_X * TILE;
        int top = FIGHT_Y * TILE;
        gc.save();
        gc.setStroke(ink);
        gc.setLineWidth(1.8);
        gc.setLineDashes(3, 2);
        gc.strokeRect(left + 4, top + 4, TILE - 8, TILE - 8);
        if (enemy == GameArt.BOMBER) {
            gc.strokeRect((enemyX - 1) * TILE + 1, top - TILE + 1, 3 * TILE - 2, 3 * TILE - 2);
        }
        gc.setLineDashes();
        double tip = left + TILE - 5;
        double midY = top + TILE / 2.0;
        double start = enemyX * TILE + 4;
        gc.setStroke(Color.web("#1a1016"));
        gc.setLineWidth(4);
        gc.strokeLine(tip, midY, start, midY);
        gc.setStroke(ink);
        gc.setLineWidth(2);
        gc.strokeLine(tip, midY, start, midY);
        gc.strokeLine(tip, midY, tip + 5, midY - 4);
        gc.strokeLine(tip, midY, tip + 5, midY + 4);
        gc.restore();
    }

    private static void corners(GraphicsContext gc, double x, double y, double w, double h, Color ink) {
        gc.setStroke(ink);
        gc.setLineWidth(2);
        for (int dx : new int[] {-1, 1}) {
            for (int dy : new int[] {-1, 1}) {
                double cornerX = dx == 1 ? x : x + w;
                double cornerY = dy == 1 ? y : y + h;
                gc.strokeLine(cornerX, cornerY, cornerX + dx * 6, cornerY);
                gc.strokeLine(cornerX, cornerY, cornerX, cornerY + dy * 6);
            }
        }
    }
}
