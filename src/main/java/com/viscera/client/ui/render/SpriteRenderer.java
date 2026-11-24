package com.viscera.client.ui.render;

import java.util.EnumMap;
import java.util.List;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/** Paints reported actors and their attack targets in map coordinates. */
public final class SpriteRenderer {
    /** A tile targeted by an announced attack.
     * @param x column
     * @param y row
     */
    public record Target(int x, int y) { }

    /** Last visible origin of a one-tile step on the rendering clock.
     * @param x previous column
     * @param y previous row
     * @param started time the step began, in seconds
     */
    public record Step(int x, int y, double started) {
        double remaining(double now, boolean reducedMotion) {
            return reducedMotion ? 0 : Math.clamp(1 - (now - started) / MOVE_SECONDS, 0, 1);
        }
    }

    static final double MOVE_SECONDS = 0.120;

    /** One visible actor and the tiles its reported attack will affect.
     * @param art character sprite
     * @param x column
     * @param y row
     * @param targets visible threatened tiles, empty when idle
     * @param hitAtSeconds time of the latest reported hit on the rendering clock, or negative infinity
     * @param step previous visible position for an ordinary move, or null to place instantly
     * @param vacant true for an empty host body the parasite can possess
     */
    public record Actor(GameArt art, int x, int y, List<Target> targets, double hitAtSeconds, Step step,
                        boolean vacant) {
        /** An actor that isn't an empty host body.
         * @param art character sprite
         * @param x column
         * @param y row
         * @param targets announced targets
         * @param hitAtSeconds latest hit time on the rendering clock
         * @param step previous visible position, or null
         */
        public Actor(GameArt art, int x, int y, List<Target> targets, double hitAtSeconds, Step step) {
            this(art, x, y, targets, hitAtSeconds, step, false);
        }
        /** Places an actor instantly and preserves the latest hit time.
         * @param art character sprite
         * @param x column
         * @param y row
         * @param targets announced targets
         * @param hitAtSeconds latest hit time on the rendering clock
         */
        public Actor(GameArt art, int x, int y, List<Target> targets, double hitAtSeconds) {
            this(art, x, y, targets, hitAtSeconds, null);
        }
        /** Creates a visible actor with no recent damage.
         * @param art character sprite
         * @param x column
         * @param y row
         * @param targets visible threatened tiles
         */
        public Actor(GameArt art, int x, int y, List<Target> targets) {
            this(art, x, y, targets, Double.NEGATIVE_INFINITY);
        }
        /** Copies the target list and checks that the artwork represents an actor. */
        public Actor {
            switch (art) {
                case GUARD, BAT, MEDIC, SCOUT, PARASITE, CRAWLER, SENTRY, HUNTER, BOMBER, WARDEN -> { }
                default -> throw new IllegalArgumentException("Expected character artwork: " + art);
            }
            targets = List.copyOf(targets);
            if (step != null && (Math.abs((long) x - step.x()) + Math.abs((long) y - step.y()) != 1
                    || !Double.isFinite(step.started()))) {
                throw new IllegalArgumentException("A step requires an adjacent origin and a finite start time");
            }
        }

        GameArt frame() {
            return art == GameArt.CRAWLER && !targets.isEmpty() ? GameArt.CRAWLER_TELEGRAPH : art;
        }
    }

    private static final int TILE = TopDownRenderer.TILE_SIZE;
    static final double FLASH_SECONDS = 0.150;
    static final double STATIC_HIT_SECONDS = 1.0;
    private static final int SPRITE_SIZE = TILE - 6;
    private static final Color WARNING = Color.web("#ff9575");
    private final EnumMap<GameArt, Image> frames = new EnumMap<>(GameArt.class);
    private List<Actor> actors = List.of();

    /** Creates an initially empty sprite layer. */
    public SpriteRenderer() { }

    void setActors(List<Actor> visible) {
        List<Actor> next = List.copyOf(visible);
        for (Actor actor : next) {
            CharacterFrames.preload(actor.art());
            if (Double.isFinite(actor.hitAtSeconds())) frames.computeIfAbsent(GameArt.HIT, GameArt::load);
        }
        actors = next;
    }

    void draw(GraphicsContext gc, boolean[][] known, double seconds, boolean reducedMotion) {
        gc.setImageSmoothing(true); // the pack's art is drawn large; smoothing keeps it clean when shrunk
        for (int i = 0; i < actors.size(); i++) {
            Actor actor = actors.get(i);
            if (visible(known, actor.x(), actor.y())) {
                Image image = CharacterFrames.frame(actor, seconds, reducedMotion);
                Rectangle2D anchor = CharacterFrames.anchor(actor.art());
                double scale = SPRITE_SIZE / Math.max(anchor.getWidth(), anchor.getHeight());
                double left = actor.x() * TILE, top = actor.y() * TILE;
                Step step = actor.step();
                if (step != null && visible(known, step.x(), step.y())) {
                    double offset = TILE * step.remaining(seconds, reducedMotion);
                    left += Math.round((step.x() - actor.x()) * offset);
                    top += Math.round((step.y() - actor.y()) * offset);
                }
                // every frame shares the idle frames' anchor, so the character never jitters
                double x0 = left + Math.floor((TILE - scale * anchor.getWidth()) / 2 - scale * anchor.getMinX());
                double y0 = top + Math.floor((TILE - scale * anchor.getHeight()) / 2 - scale * anchor.getMinY());
                if (actor.vacant()) {
                    drawVacancy(gc, left + TILE / 2.0, top + TILE - 5, TILE * 0.36, seconds, reducedMotion);
                    gc.setGlobalAlpha(VACANT_ALPHA); // an empty body: present, but nobody home
                }
                gc.drawImage(image, x0, y0, scale * image.getWidth(), scale * image.getHeight());
                gc.setGlobalAlpha(1);
                drawHit(gc, actor, seconds, reducedMotion, left + TILE / 2,
                        top + TILE / 2, frames.get(GameArt.HIT));
            }
        }
        for (int i = 0; i < actors.size(); i++) {
            Actor actor = actors.get(i);
            if (!visible(known, actor.x(), actor.y())) {
                continue;
            }
            for (int j = 0; j < actor.targets().size(); j++) {
                Target target = actor.targets().get(j);
                if (visible(known, target.x(), target.y())) {
                    int x = target.x() * TILE + 2;
                    int y = target.y() * TILE + 2;
                    gc.setStroke(Color.BLACK);
                    gc.setLineWidth(3);
                    gc.strokeRect(x, y, TILE - 4, TILE - 4);
                    gc.setStroke(WARNING);
                    gc.setLineWidth(1);
                    gc.strokeRect(x, y, TILE - 4, TILE - 4);
                    gc.strokeLine(x + 2, y + 8, x + 8, y + 2);
                    gc.strokeLine(x + TILE - 12, y + TILE - 6, x + TILE - 6, y + TILE - 12);
                }
            }
        }
    }

    /** How solid an empty host body is drawn. */
    static final double VACANT_ALPHA = 0.62;
    private static final Color VACANT = Color.web("#7DE3D1");

    /** The marker under an empty host body: a soft ring on the floor that says "possess me".
     * It breathes slowly; under reduced motion it holds still with a dashed outline.
     * @param gc destination
     * @param cx centre of the ring
     * @param cy centre of the ring (the body's feet)
     * @param radius horizontal radius of the ring
     * @param seconds rendering clock
     * @param reducedMotion hold still
     */
    static void drawVacancy(GraphicsContext gc, double cx, double cy, double radius, double seconds,
                            boolean reducedMotion) {
        double pulse = reducedMotion ? 0.7 : 0.55 + 0.3 * Math.sin(seconds * 2.4);
        gc.save();
        gc.setStroke(VACANT);
        gc.setLineWidth(1.5);
        if (reducedMotion) {
            gc.setLineDashes(3, 2);
        }
        gc.setGlobalAlpha(pulse);
        gc.strokeOval(cx - radius, cy - radius * 0.42, radius * 2, radius * 0.84);
        gc.setGlobalAlpha(pulse * 0.25);
        gc.setFill(VACANT);
        gc.fillOval(cx - radius, cy - radius * 0.42, radius * 2, radius * 0.84);
        gc.restore();
    }

    static double hitOpacity(double hit, double now, boolean reducedMotion) {
        double duration = reducedMotion ? STATIC_HIT_SECONDS : FLASH_SECONDS;
        if (!Double.isFinite(hit) || now < hit || now >= hit + duration) return 0;
        return reducedMotion ? 1 : 1 - (now - hit) / duration;
    }

    static void drawHit(GraphicsContext gc, Actor actor, double now, boolean reducedMotion,
                        double cx, double cy, Image burst) {
        double opacity = hitOpacity(actor.hitAtSeconds(), now, reducedMotion);
        if (opacity == 0) return;
        gc.save();
        if (reducedMotion) {
            // Hold a stationary, shape-coded mark beside the sprite.
            gc.setFill(Color.BLACK);
            gc.fillRect(cx + 4, cy - 13, 9, 15);
            gc.setFill(Color.WHITE);
            gc.fillRect(cx + 7, cy - 11, 3, 7);
            gc.fillRect(cx + 7, cy - 2, 3, 2);
        } else {
            gc.setGlobalAlpha(opacity);
            gc.drawImage(burst, cx - 12, cy - 12, 24, 24);
        }
        gc.restore();
    }

    private static boolean visible(boolean[][] known, int x, int y) {
        return y >= 0 && y < known.length && x >= 0 && x < known[y].length && known[y][x];
    }
}

