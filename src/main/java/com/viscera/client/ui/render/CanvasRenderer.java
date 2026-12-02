package com.viscera.client.ui.render;

import java.util.List;
import javafx.scene.canvas.GraphicsContext;

/** A floor projection with a cached terrain layer and replaceable visible actors. */
public interface CanvasRenderer {
    /** Updates the reported actors.
     * @param actors actors and their announced attacks
     */
    void setActors(List<SpriteRenderer.Actor> actors);

    /** Updates the one-off animations playing on the map (deaths, abilities, possessions).
     * Renderers without them ignore it.
     * @param flourishes the animations, each with its start time
     */
    default void setFlourishes(List<SpriteRenderer.Flourish> flourishes) {
    }

    /** Updates the effect bursts and floating numbers playing over the map.
     * Renderers without them ignore it.
     * @param bursts effects-pack bursts, each with its start time
     * @param popups floating numbers, each with its start time
     */
    default void setEffects(List<EffectLayer.Burst> bursts, List<EffectLayer.Popup> popups) {
    }

    /** Paints the viewport.
     * @param gc destination canvas
     * @param seconds elapsed animation time
     * @param reducedMotion use static belief markers
     * @param camera scroll offsets in projected pixels
     */
    void render(GraphicsContext gc, double seconds, boolean reducedMotion, Camera2D camera);

    /** Switches the high-contrast look (white and yellow outlines on black, GDD accessibility).
     * Renderers that have no such look ignore it.
     * @param on true for high contrast
     */
    default void setHighContrast(boolean on) {
    }

    /** Carries on from the renderer this one replaces, animating the tiles whose look changed.
     * Renderers without such animation ignore it.
     * @param previous      the renderer being replaced, may be null
     * @param seconds       the current animation time
     * @param lieCaught     whether this change caught a lie
     * @param reducedMotion change at once, with no motion or flash
     */
    default void continueFrom(CanvasRenderer previous, double seconds, boolean lieCaught, boolean reducedMotion) {
    }

    /** Tells the renderer where the parasite is, for the light around it. Ignored by default.
     * @param x column
     * @param y row
     */
    default void setFocus(int x, int y) {
    }

    /** Starts the 1.8-second exit door opening animation (door_01 through door_04).
     * @param startSeconds animation clock time when the floor was cleared
     */
    default void startDoorOpenAnimation(double startSeconds) {
    }
}

