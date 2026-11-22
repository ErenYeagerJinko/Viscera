package com.viscera.client.ui.input;

/**
 * An enemy the player could target, as far as the input code needs to know.
 *
 * @param id enemy id, used to break ties in a stable way
 * @param x  column
 * @param y  row
 */
public record TargetCandidate(String id, int x, int y) {
}
