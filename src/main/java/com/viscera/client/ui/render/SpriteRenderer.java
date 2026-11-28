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

    /** A one-off animation that plays where something happened: a death, an ability, a
     * possession or an ejection. It comes from the server's turn, so it is told once and then
     * plays out on the rendering clock.
     * @param art the character whose strip plays
     * @param strip {@code death}, {@code ability}, {@code possess} or {@code eject}
     * @param x column
     * @param y row
     * @param started when it began, on the rendering clock
     */
    public record Flourish(GameArt art, String strip, int x, int y, double started) {
        /** Checks the strip name and the start time. */
        public Flourish {
            if (!List.of("death", "ability", "possess", "eject").contains(strip)) {
                throw new IllegalArgumentException("Unknown strip: " + strip);
            }
            if (!Double.isFinite(started)) {
                throw new IllegalArgumentException("A flourish needs a finite start time");
            }
        }

        boolean death() {
            return strip.equals("death");
        }

        /** How solid it is at this moment, 0 when it isn't showing. */
        double opacity(double now, boolean reducedMotion) {
            return CharacterFrames.oneShotOpacity(death(), CharacterFrames.strip(art, strip).length,
                    now - started, reducedMotion);
        }

        Image frame(double now) {
            Image[] frames = CharacterFrames.strip(art, strip);
            return frames[CharacterFrames.oneShotIndex(frames.length, now - started)];
        }

        /** Whether this strip stands in for the actor, which is hidden while it plays (an ability
         * or an ejection is the character itself moving; a possession plays over the host). */
        boolean covers(Actor actor, double now, boolean reducedMotion) {
            return (strip.equals("ability") || strip.equals("eject")) && actor.art() == art
                    && actor.x() == x && actor.y() == y && opacity(now, reducedMotion) > 0;
        }

        /** True once it has finished, whatever the motion setting.
         * @param now the rendering clock
         * @return true when it can be dropped
         */
        public boolean over(double now) {
            return now - started > CharacterFrames.strip(art, strip).length / CharacterFrames.ONE_SHOT_FPS
                    + CharacterFrames.DEATH_FADE + CharacterFrames.STILL_DEATH;
        }
    }

    /** One visible actor and the tiles its reported attack will affect.
     * @param art character sprite
     * @param x column
     * @param y row
     * @param targets visible threatened tiles, empty when idle
     * @param hitAtSeconds time of the latest reported hit on the rendering clock, or negative infinity
     * @param step previous visible position for an ordinary move, or null to place instantly
     * @param vacant true for an empty host body the parasite can possess
     * @param next the adjacent tile this enemy announced it will step onto, or null
     */
    public record Actor(GameArt art, int x, int y, List<Target> targets, double hitAtSeconds, Step step,
                        boolean vacant, Target next) {
        /** An actor that hasn't announced a step.
         * @param art character sprite
         * @param x column
         * @param y row
         * @param targets announced targets
         * @param hitAtSeconds latest hit time on the rendering clock
         * @param step previous visible position, or null
         * @param vacant true for an empty host body
         */
        public Actor(GameArt art, int x, int y, List<Target> targets, double hitAtSeconds, Step step,
                     boolean vacant) {
            this(art, x, y, targets, hitAtSeconds, step, vacant, null);
        }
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
                case GUARD, BAT, MEDIC, SCOUT, DIVER, GHOST, MINER,
                     PARASITE, CRAWLER, SENTRY, HUNTER, BOMBER, LEECH, SPITTER, TANK, WARDEN -> { }
                default -> throw new IllegalArgumentException("Expected character artwork: " + art);
            }
            targets = List.copyOf(targets);
            if (step != null && (Math.abs((long) x - step.x()) + Math.abs((long) y - step.y()) != 1
                    || !Double.isFinite(step.started()))) {
                throw new IllegalArgumentException("A step requires an adjacent origin and a finite start time");
            }
            if (next != null && Math.abs((long) next.x() - x) + Math.abs((long) next.y() - y) != 1) {
                throw new IllegalArgumentException("An announced step must be to an adjacent tile");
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
    private List<Flourish> flourishes = List.of();
    private List<EffectLayer.Burst> bursts = List.of();
    private List<EffectLayer.Popup> popups = List.of();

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

    void setEffects(List<EffectLayer.Burst> nextBursts, List<EffectLayer.Popup> nextPopups) {
        bursts = List.copyOf(nextBursts);
        popups = List.copyOf(nextPopups);
        for (EffectLayer.Burst b : bursts) {
            EffectLayer.preload(b.effect());
        }
    }

    void setFlourishes(List<Flourish> playing) {
        List<Flourish> next = List.copyOf(playing);
        for (Flourish f : next) {
            CharacterFrames.strip(f.art(), f.strip());
            CharacterFrames.anchor(f.art());
        }
        flourishes = next;
    }

    /** Whether a flourish is playing in place of this actor. */
    static boolean covered(List<Flourish> flourishes, Actor actor, double now, boolean reducedMotion) {
        for (int i = 0; i < flourishes.size(); i++) {
            if (flourishes.get(i).covers(actor, now, reducedMotion)) {
                return true;
            }
        }
        return false;
    }

    void draw(GraphicsContext gc, boolean[][] known, double seconds, boolean reducedMotion) {
        gc.setImageSmoothing(true); // the pack's art is drawn large; smoothing keeps it clean when shrunk
        for (int i = 0; i < actors.size(); i++) {
            Actor actor = actors.get(i);
            if (visible(known, actor.x(), actor.y()) && !covered(flourishes, actor, seconds, reducedMotion)) {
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
        for (int i = 0; i < flourishes.size(); i++) {
            Flourish f = flourishes.get(i);
            double opacity = f.opacity(seconds, reducedMotion);
            if (opacity > 0 && visible(known, f.x(), f.y())) {
                Rectangle2D anchor = CharacterFrames.anchor(f.art());
                double scale = SPRITE_SIZE / Math.max(anchor.getWidth(), anchor.getHeight());
                gc.setGlobalAlpha(opacity);
                if (f.art() == GameArt.SPITTER && "ability".equals(f.strip())) {
                    drawSpitterAbility(gc, f, anchor, scale, seconds, known);
                } else {
                    Image image = f.frame(seconds);
                    double x0 = f.x() * TILE + Math.floor((TILE - scale * anchor.getWidth()) / 2 - scale * anchor.getMinX());
                    double y0 = f.y() * TILE + Math.floor((TILE - scale * anchor.getHeight()) / 2 - scale * anchor.getMinY());
                    gc.drawImage(image, x0, y0, scale * image.getWidth(), scale * image.getHeight());
                }
                gc.setGlobalAlpha(1);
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
            Target next = actor.next();
            if (next != null && visible(known, next.x(), next.y())) {
                drawHeading(gc, next.x() * TILE + TILE / 2.0, next.y() * TILE + TILE / 2.0,
                        next.x() - actor.x(), next.y() - actor.y(), FLAT, seconds, reducedMotion);
            }
        }
        for (int i = 0; i < bursts.size(); i++) {
            EffectLayer.Burst b = bursts.get(i);
            if (visible(known, b.x(), b.y())) {
                EffectLayer.drawBurst(gc, b, b.x() * TILE + TILE / 2.0, b.y() * TILE + TILE / 2.0, TILE, seconds,
                        reducedMotion);
            }
        }
        for (int i = 0; i < popups.size(); i++) {
            EffectLayer.Popup p = popups.get(i);
            if (visible(known, p.x(), p.y())) {
                EffectLayer.drawPopup(gc, p, p.x() * TILE + TILE / 2.0, p.y() * TILE + 6, TILE, seconds, reducedMotion);
            }
        }
    }

    private void drawSpitterAbility(GraphicsContext gc, Flourish f, Rectangle2D anchor, double scale,
                                    double seconds, boolean[][] known) {
        Image[] frames = CharacterFrames.strip(GameArt.SPITTER, "ability");
        if (frames.length == 0) {
            return;
        }
        int idx = CharacterFrames.oneShotIndex(frames.length, seconds - f.started());
        // Player/host is the first actor; flip horizontally if player is to the left of Spitter
        boolean flip = !actors.isEmpty() && actors.get(0).x() < f.x();
        double y0 = f.y() * TILE + Math.floor((TILE - scale * anchor.getHeight()) / 2 - scale * anchor.getMinY());

        if ((idx == 3 || idx == 4) && frames.length >= 5) {
            // Frame 4 (index 3) on Spitter tile, Frame 5 (index 4) simultaneously on adjacent tile
            drawFlippedOrNormal(gc, frames[3], f.x(), y0, anchor, scale, flip);
            int adjX = f.x() + (flip ? -1 : 1);
            if (visible(known, adjX, f.y())) {
                drawFlippedOrNormal(gc, frames[4], adjX, y0, anchor, scale, flip);
            }
        } else {
            // Frame 6 (index 5) and earlier frames render only on Spitter tile
            drawFlippedOrNormal(gc, frames[idx], f.x(), y0, anchor, scale, flip);
        }
    }

    private static void drawFlippedOrNormal(GraphicsContext gc, Image img, int tileX, double y0,
                                            Rectangle2D anchor, double scale, boolean flip) {
        double w = scale * img.getWidth();
        double h = scale * img.getHeight();
        double x0 = tileX * TILE + Math.floor((TILE - scale * anchor.getWidth()) / 2 - scale * anchor.getMinX());
        if (!flip) {
            gc.drawImage(img, x0, y0, w, h);
        } else {
            double center = tileX * TILE + TILE / 2.0;
            double flippedX = center + (center - (x0 + w));
            gc.save();
            gc.translate(flippedX + w, y0);
            gc.scale(-1, 1);
            gc.drawImage(img, 0, 0, w, h);
            gc.restore();
        }
    }

    private static final Color HEADING = Color.web("#F2D49B");
    /** Seconds for the next-step arrows to drift once along the way the enemy will walk. */
    static final double HEADING_CYCLE = 0.9;

    /** The two-stroke chevron for an announced step, pointing along (ux, uy) and centred on (cx, cy).
     * Returned as {tipX, tipY, wingAX, wingAY, wingBX, wingBY}.
     * @param cx centre x
     * @param cy centre y
     * @param ux direction x (any length)
     * @param uy direction y (any length)
     * @param size overall length of the chevron's wings
     * @return the three points of the chevron
     */
    static double[] chevron(double cx, double cy, double ux, double uy, double size) {
        double length = Math.hypot(ux, uy);
        double dx = ux / length, dy = uy / length;
        double back = size * 0.28, side = size * 0.42;
        return new double[]{cx + dx * back, cy + dy * back,
                cx - dx * back - dy * side, cy - dy * back + dx * side,
                cx - dx * back + dy * side, cy - dy * back - dx * side};
    }

    /** Top-down tiles: one tile step is one tile on screen. {x step on screen, y step on screen}. */
    static final double[] FLAT = {TILE, 0, 0, TILE};
    /** How long the chevron is, in tiles. */
    private static final double HEADING_SIZE = 0.62;
    private static final double[] XS = new double[3], YS = new double[3];
    private static final int[] WING_TIP_WING = {1, 0, 2};

    /** Where an enemy will walk next: a pale double chevron lying on that tile, pointing the way it is
     * going. It is shaped unlike the attack reticle, so the two never rely on colour. The arrows drift
     * along the path; under reduced motion they hold still. The chevron is laid out in tile units and
     * then put on the floor with {@code basis}, so in the isometric view it lies flat on the diamond.
     * @param gc destination
     * @param cx centre of the next tile on screen
     * @param cy centre of the next tile on screen
     * @param stepX the step in columns (-1, 0 or 1)
     * @param stepY the step in rows (-1, 0 or 1)
     * @param basis where one column and one row land on screen: {colX, colY, rowX, rowY}
     * @param seconds rendering clock
     * @param reducedMotion hold still
     */
    static void drawHeading(GraphicsContext gc, double cx, double cy, int stepX, int stepY, double[] basis,
                            double seconds, boolean reducedMotion) {
        double phase = reducedMotion ? 0.5 : (seconds / HEADING_CYCLE) % 1;
        double drift = (phase - 0.5) * HEADING_SIZE * 0.3;
        double fade = reducedMotion ? 0.9 : 0.55 + 0.4 * Math.sin(Math.PI * phase);
        gc.save();
        gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        gc.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        for (int k = 0; k < 2; k++) {
            double offset = drift + (k - 0.5) * HEADING_SIZE * 0.34;
            double[] p = chevron(stepX * offset, stepY * offset, stepX, stepY, HEADING_SIZE);
            for (int i = 0; i < 3; i++) {
                int point = WING_TIP_WING[i];
                double u = p[2 * point], v = p[2 * point + 1];
                XS[i] = cx + u * basis[0] + v * basis[2];
                YS[i] = cy + u * basis[1] + v * basis[3];
            }
            gc.setGlobalAlpha(k == 0 ? fade * 0.6 : fade);
            gc.setStroke(Color.BLACK);
            gc.setLineWidth(3.2);
            gc.strokePolyline(XS, YS, 3);
            gc.setStroke(HEADING);
            gc.setLineWidth(1.6);
            gc.strokePolyline(XS, YS, 3);
        }
        gc.restore();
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

