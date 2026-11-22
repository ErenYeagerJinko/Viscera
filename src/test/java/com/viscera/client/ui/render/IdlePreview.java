package com.viscera.client.ui.render;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.util.Duration;

/** Plays a character's original idle frames in the sprite inspector. */
final class IdlePreview {
    private static final int FRAME_MILLIS = 125;

    private IdlePreview() {
    }

    static Runnable play(GameArt selected, Canvas canvas) {
        String name = selected.name().toLowerCase(Locale.ROOT);
        String folder = switch (selected) {
            case PARASITE -> "parasite";
            case BAT, GUARD, MEDIC, SCOUT -> "hosts/" + name;
            case CRAWLER, SENTRY, BOMBER, HUNTER, WARDEN -> "enemies/" + name;
            default -> null;
        };
        if (folder == null) {
            return () -> { };
        }

        List<Image> frames = new ArrayList<>();
        for (int index = 0; ; index++) {
            String path = String.format(Locale.ROOT, "/characters/%s/idle/idle_%02d.png", folder, index);
            URL resource = IdlePreview.class.getResource(path);
            if (resource == null) {
                break;
            }
            Image frame = new Image(resource.toExternalForm());
            if (frame.isError()) {
                return () -> { };
            }
            frames.add(frame);
        }
        if (frames.size() < 2) {
            return () -> { };
        }

        // The first Guard and Medic sprites sit farther left on their source sheets.
        int firstOffset = switch (selected) {
            case GUARD -> 20;
            case MEDIC -> 18;
            default -> 0;
        };
        Rectangle2D bounds = animationBounds(frames, firstOffset);
        if (bounds.getWidth() == 0 || bounds.getHeight() == 0) {
            return () -> { };
        }

        Timeline loop = new Timeline();
        for (int index = 0; index < frames.size(); index++) {
            Image image = frames.get(index);
            int offset = index == 0 ? firstOffset : 0;
            loop.getKeyFrames().add(new KeyFrame(Duration.millis(index * FRAME_MILLIS),
                    event -> draw(canvas, image, offset, bounds)));
        }
        loop.getKeyFrames().add(new KeyFrame(Duration.millis(frames.size() * FRAME_MILLIS)));
        loop.setCycleCount(Animation.INDEFINITE);
        draw(canvas, frames.getFirst(), firstOffset, bounds);
        loop.play();
        return loop::stop;
    }

    private static Rectangle2D animationBounds(List<Image> frames, int firstOffset) {
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = 0;
        int bottom = 0;
        for (int index = 0; index < frames.size(); index++) {
            Image frame = frames.get(index);
            PixelReader pixels = frame.getPixelReader();
            int offset = index == 0 ? firstOffset : 0;
            for (int y = 0; y < (int) frame.getHeight(); y++) {
                for (int x = 0; x < (int) frame.getWidth(); x++) {
                    if ((pixels.getArgb(x, y) >>> 24) != 0) {
                        left = Math.min(left, x + offset);
                        right = Math.max(right, x + offset + 1);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y + 1);
                    }
                }
            }
        }
        return right == 0 ? Rectangle2D.EMPTY : new Rectangle2D(left, top, right - left, bottom - top);
    }

    private static void draw(Canvas canvas, Image frame, int offset, Rectangle2D bounds) {
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        double scale = Math.min(width / bounds.getWidth(), height / bounds.getHeight());
        double x = (width - scale * bounds.getWidth()) / 2 + scale * (offset - bounds.getMinX());
        double y = (height - scale * bounds.getHeight()) / 2 - scale * bounds.getMinY();
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.clearRect(0, 0, width, height);
        graphics.setImageSmoothing(false);
        graphics.drawImage(frame, x, y, frame.getWidth() * scale, frame.getHeight() * scale);
    }
}
