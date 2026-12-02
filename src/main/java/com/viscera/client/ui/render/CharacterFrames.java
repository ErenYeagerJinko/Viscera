package com.viscera.client.ui.render;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

/**
 * The team's frame-by-frame character animations, loaded once and shared by both views.
 *
 * <p>Every frame of a character has the same canvas, so a character is placed by the
 * opaque bounds of its idle frames (its anchor). Frames that reach further, like a lunge
 * or a death, spill over the tile instead of shrinking the character.</p>
 */
final class CharacterFrames {

    /** What a character is doing, which picks its animation. */
    enum Action {
        /** Standing still, looping. */
        IDLE,
        /** Walking one tile. */
        MOVE,
        /** Winding up an attack on the marked tiles, looping. */
        TELEGRAPH
    }

    /** Idle loop speed. */
    static final double IDLE_FPS = 8;
    /** Telegraph loop speed, a little faster so the threat reads as tense. */
    static final double TELEGRAPH_FPS = 12;
    /** How long the walk cycle plays after a step starts; longer than the slide so it reads. */
    static final double MOVE_SECONDS = 0.40;

    /** Speed of the one-off strips: a death, an ability, a possession or an ejection. */
    static final double ONE_SHOT_FPS = 14;
    /** How long a fallen body takes to fade once its death strip has played. */
    static final double DEATH_FADE = 0.35;
    /** How long reduced motion shows the fallen pose, with no animation, before it goes. */
    static final double STILL_DEATH = 0.8;

    private static final int MAX_FRAMES = 32;
    private static final Map<String, Image[]> FRAMES = new HashMap<>();
    private static final Map<GameArt, Rectangle2D> ANCHORS = new HashMap<>();

    private CharacterFrames() {
    }

    /** The animation an actor is in at this moment.
     * @param actor the actor
     * @param seconds the rendering clock
     * @param reducedMotion whether motion is reduced
     * @return the action whose frames to draw
     */
    static Action action(SpriteRenderer.Actor actor, double seconds, boolean reducedMotion) {
        if (!actor.targets().isEmpty()) {
            return Action.TELEGRAPH;
        }
        SpriteRenderer.Step step = actor.step();
        if (!reducedMotion && step != null && seconds >= step.started() && seconds - step.started() < MOVE_SECONDS) {
            return Action.MOVE;
        }
        return Action.IDLE;
    }

    /** Which frame of an animation to show.
     * @param action the animation
     * @param count number of frames it has
     * @param elapsed seconds since it started (for loops, the clock plus the actor's phase)
     * @param reducedMotion hold one still frame
     * @return a frame index in {@code [0, count)}
     */
    static int frameIndex(Action action, int count, double elapsed, boolean reducedMotion) {
        if (count <= 1) {
            return 0;
        }
        if (reducedMotion) {
            // a still pose; the telegraph holds its wound-up middle so the threat still shows
            return action == Action.TELEGRAPH ? count / 2 : 0;
        }
        return switch (action) {
            case IDLE -> Math.floorMod((long) Math.floor(elapsed * IDLE_FPS), count);
            case TELEGRAPH -> Math.floorMod((long) Math.floor(elapsed * TELEGRAPH_FPS), count);
            case MOVE -> (int) Math.clamp(Math.floor(elapsed / MOVE_SECONDS * count), 0, count - 1);
        };
    }

    /** The pack folder (under {@code /characters}) holding an animation, or null when the
     * character has no frames of its own for it.
     * @param art the character
     * @param action the animation
     * @param dx horizontal direction of the step, for the parasite's walk
     * @param dy vertical direction of the step
     * @return a path like {@code hosts/guard/move}, or null
     */
    static String folder(GameArt art, Action action, int dx, int dy) {
        String root = root(art);
        if (root == null) {
            return null;
        }
        String name = switch (action) {
            case IDLE -> "idle";
            case TELEGRAPH -> art == GameArt.PARASITE ? null : "attack";
            case MOVE -> dx > 0 ? "move_right" : dx < 0 ? "move_left" : dy < 0 ? "move_up" : "move_down";
        };
        return name == null ? null : root + "/" + name;
    }

    private static String root(GameArt art) {
        return switch (art) {
            case PARASITE -> "parasite";
            case GUARD, BAT, SCOUT, MEDIC, DIVER, GHOST, MINER -> "hosts/" + art.name().toLowerCase();
            case CRAWLER, SENTRY, BOMBER, HUNTER, LEECH, SPITTER, TANK -> "enemies/" + art.name().toLowerCase();
            case WARDEN -> "enemies/boss_warden";
            default -> null;
        };
    }

    /** The frames of a one-off strip, such as {@code death} or {@code ability}; empty when the
     * character has none. Call on the JavaFX thread.
     * @param art the character
     * @param strip the strip's folder name
     * @return the frames in order
     */
    static Image[] strip(GameArt art, String strip) {
        String root = root(art);
        return root == null ? new Image[0] : frames(root + "/" + strip);
    }

    /** Which frame of a one-off strip to show: it plays once and then holds its last frame.
     * @param count number of frames
     * @param elapsed seconds since it started
     * @return a frame index in {@code [0, count)}
     */
    static int oneShotIndex(int count, double elapsed) {
        return (int) Math.clamp(Math.floor(elapsed * ONE_SHOT_FPS), 0, Math.max(0, count - 1));
    }

    /** How solid a one-off strip is drawn, or 0 once it is over (or before it starts).
     * A death plays, then the body fades; under reduced motion the fallen pose just shows for a
     * moment. Other strips play once and end; under reduced motion they are skipped.
     * @param death true for a death strip
     * @param count number of frames
     * @param elapsed seconds since it started
     * @param reducedMotion whether motion is reduced
     * @return opacity in {@code [0, 1]}
     */
    static double oneShotOpacity(boolean death, int count, double elapsed, boolean reducedMotion) {
        if (count == 0 || elapsed < 0) {
            return 0;
        }
        if (reducedMotion) {
            return death && elapsed < STILL_DEATH ? 1 : 0;
        }
        double playing = count / ONE_SHOT_FPS;
        if (elapsed < playing) {
            return 1;
        }
        return death && elapsed < playing + DEATH_FADE ? 1 - (elapsed - playing) / DEATH_FADE : 0;
    }

    /** The current frame for an actor, falling back to its idle loop and then its single still.
     * Call on the JavaFX thread.
     * @param actor the actor
     * @param seconds the rendering clock
     * @param reducedMotion whether motion is reduced
     * @return the image to draw; every frame of one character has the same size
     */
    static Image frame(SpriteRenderer.Actor actor, double seconds, boolean reducedMotion) {
        Action action = action(actor, seconds, reducedMotion);
        SpriteRenderer.Step step = actor.step();
        int dx = step == null ? 0 : actor.x() - step.x();
        int dy = step == null ? 0 : actor.y() - step.y();
        Image[] frames = frames(folder(actor.art(), action, dx, dy));
        if (frames.length == 0) {
            action = Action.IDLE;
            frames = frames(folder(actor.art(), Action.IDLE, 0, 0));
        }
        if (frames.length == 0) {
            return actor.art().load();
        }
        double elapsed = action == Action.MOVE ? seconds - step.started() : seconds + phase(actor);
        return frames[frameIndex(action, frames.length, elapsed, reducedMotion)];
    }

    /** Loads every frame of a character's animations ahead of use, so the first step doesn't stall.
     * @param art the character
     */
    static void preload(GameArt art) {
        for (Action action : Action.values()) {
            frames(folder(art, action, 1, 0));
        }
        if (art == GameArt.PARASITE) {
            frames(folder(art, Action.MOVE, -1, 0));
            frames(folder(art, Action.MOVE, 0, 1));
            frames(folder(art, Action.MOVE, 0, -1));
        }
        anchor(art);
    }

    /** The opaque bounds of a character's idle frames, in source pixels: what is fitted to a tile.
     * @param art the character
     * @return the bounds every frame of that character is placed by
     */
    static Rectangle2D anchor(GameArt art) {
        return ANCHORS.computeIfAbsent(art, a -> {
            Image[] idle = frames(folder(a, Action.IDLE, 0, 0));
            if (idle.length == 0) {
                Image still = a.load();
                return new Rectangle2D(0, 0, still.getWidth(), still.getHeight());
            }
            int w = (int) idle[0].getWidth(), h = (int) idle[0].getHeight();
            int[] widths = new int[idle.length];
            int[] heights = new int[idle.length];
            List<PixelReader> readers = new ArrayList<>();
            for (int k = 0; k < idle.length; k++) {
                widths[k] = (int) idle[k].getWidth();
                heights[k] = (int) idle[k].getHeight();
                readers.add(idle[k].getPixelReader());
            }
            int[] box = opaqueBounds(w, h, (x, y) -> {
                int alpha = 0;
                for (int k = 0; k < readers.size(); k++) {
                    if (x < widths[k] && y < heights[k]) {
                        alpha = Math.max(alpha, readers.get(k).getArgb(x, y) >>> 24);
                    }
                }
                return alpha;
            });
            return box == null ? new Rectangle2D(0, 0, w, h) : new Rectangle2D(box[0], box[1], box[2], box[3]);
        });
    }

    /** The smallest box holding every clearly visible pixel; faint glow below the threshold is left out.
     * @param width image width
     * @param height image height
     * @param alphaAt alpha (0–255) at a pixel
     * @return {x, y, width, height}, or null when nothing is visible
     */
    static int[] opaqueBounds(int width, int height, IntBinaryOperator alphaAt) {
        int minX = width, minY = height, maxX = -1, maxY = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (alphaAt.applyAsInt(x, y) > 40) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < 0 ? null : new int[]{minX, minY, maxX - minX + 1, maxY - minY + 1};
    }

    /** A steady offset per actor so a room of idle enemies doesn't breathe in unison. */
    private static double phase(SpriteRenderer.Actor actor) {
        return ((actor.art().ordinal() * 31 + actor.x() * 7 + actor.y() * 13) % 17) / 17.0;
    }

    private static Image[] frames(String folder) {
        if (folder == null) {
            return new Image[0];
        }
        return FRAMES.computeIfAbsent(folder, f -> {
            String name = f.substring(f.lastIndexOf('/') + 1);
            List<Image> list = new ArrayList<>();
            for (int i = 1; i <= MAX_FRAMES; i++) {
                URL url = com.viscera.client.ui.ResourceLoader.url(CharacterFrames.class,
                        String.format("/character/%s/%s_%02d.png", f, name, i));
                if (url == null && "move_right".equals(name)) {
                    url = com.viscera.client.ui.ResourceLoader.url(CharacterFrames.class,
                            String.format("/character/%s/move_left_%02d.png", f, i));
                }
                if (url == null) {
                    break;
                }
                Image image = new Image(url.toExternalForm());
                if (image.isError()) {
                    break;
                }
                list.add(image);
            }
            return list.toArray(new Image[0]);
        });
    }
}
