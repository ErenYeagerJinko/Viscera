package com.viscera.client.ui.render;

/** Tracks the viewport's top-left corner in map pixels. */
public final class Camera2D {
    private static final double FOLLOW = 0.15;
    private final double mapWidth;
    private final double mapHeight;
    private double maxX, maxY, x, y, targetX, targetY, viewWidth, viewHeight;

    /**
     * Creates a camera at the top-left of a floor.
     * @param mapWidth floor width in pixels
     * @param mapHeight floor height in pixels
     * @param width viewport width in pixels
     * @param height viewport height in pixels
     */
    public Camera2D(double mapWidth, double mapHeight, double width, double height) {
        if (!(mapWidth > 0 && mapHeight > 0)) {
            throw new IllegalArgumentException("Floor dimensions must be positive");
        }
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        resize(width, height);
    }

    /** Updates the bounds and immediately brings both positions inside the new limits.
     * @param width viewport width
     * @param height viewport height
     */
    public void resize(double width, double height) {
        if (!(width >= 0 && height >= 0)) {
            throw new IllegalArgumentException("Viewport dimensions must be nonnegative");
        }
        viewWidth = width;
        viewHeight = height;
        maxX = Math.max(0, mapWidth - width);
        maxY = Math.max(0, mapHeight - height);
        x = Math.min(x, maxX);
        y = Math.min(y, maxY);
        targetX = Math.min(targetX, maxX);
        targetY = Math.min(targetY, maxY);
    }

    /** Moves the destination relative to the last requested position.
     * @param dx horizontal movement in pixels
     * @param dy vertical movement in pixels
     */
    public void panBy(double dx, double dy) {
        targetX = Math.clamp(targetX + dx, 0, maxX);
        targetY = Math.clamp(targetY + dy, 0, maxY);
    }

    /** Sets the destination so a map point ends up in the middle of the viewport, within the map bounds.
     * @param mapX point to centre on, in map pixels
     * @param mapY point to centre on, in map pixels
     */
    public void centerOn(double mapX, double mapY) {
        targetX = Math.clamp(mapX - viewWidth / 2, 0, maxX);
        targetY = Math.clamp(mapY - viewHeight / 2, 0, maxY);
    }

    /** Advances towards the destination by one frame.
     * @param reducedMotion jump directly to the destination
     */
    public void update(boolean reducedMotion) {
        x = advance(x, targetX, reducedMotion);
        y = advance(y, targetY, reducedMotion);
    }

    private static double advance(double position, double target, boolean instant) {
        return instant || Math.abs(target - position) < 0.5 ? target : position + FOLLOW * (target - position);
    }

    /** Returns the horizontal scroll offset.
     * @return pixels from the left edge
     */
    public double x() { return x; }

    /** Returns the vertical scroll offset.
     * @return pixels from the top edge
     */
    public double y() { return y; }
}

