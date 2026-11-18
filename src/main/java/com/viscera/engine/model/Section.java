package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

public class Section implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final int sectionIndex;
    private final int startX;
    private final int startY;
    private final int width;
    private final int height;
    private float previewDurationSeconds;
    private boolean previewExpired;

    public Section(int sectionIndex, int startX, int startY, int width, int height, float previewDurationSeconds) {
        this.sectionIndex = sectionIndex;
        this.startX = startX;
        this.startY = startY;
        this.width = width;
        this.height = height;
        this.previewDurationSeconds = previewDurationSeconds;
        this.previewExpired = false;
    }

    public boolean contains(Position pos) {
        if (pos == null) {
            return false;
        }
        return contains(pos.getX(), pos.getY());
    }

    public boolean contains(int x, int y) {
        return x >= startX && x < (startX + width) && y >= startY && y < (startY + height);
    }

    public int getSectionIndex() {
        return sectionIndex;
    }

    public int getStartX() {
        return startX;
    }

    public int getStartY() {
        return startY;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getEndX() {
        return startX + width;
    }

    public int getEndY() {
        return startY + height;
    }

    public float getPreviewDurationSeconds() {
        return previewDurationSeconds;
    }

    public void setPreviewDurationSeconds(float previewDurationSeconds) {
        this.previewDurationSeconds = previewDurationSeconds;
    }

    public boolean isPreviewExpired() {
        return previewExpired;
    }

    public void setPreviewExpired(boolean previewExpired) {
        this.previewExpired = previewExpired;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Section section = (Section) o;
        return sectionIndex == section.sectionIndex &&
               startX == section.startX &&
               startY == section.startY &&
               width == section.width &&
               height == section.height;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sectionIndex, startX, startY, width, height);
    }

    @Override
    public String toString() {
        return "Section{" +
                "index=" + sectionIndex +
                ", bounds=[" + startX + "," + startY + " to " + getEndX() + "," + getEndY() + "]" +
                ", preview=" + previewDurationSeconds + "s" +
                ", expired=" + previewExpired +
                '}';
    }
}
