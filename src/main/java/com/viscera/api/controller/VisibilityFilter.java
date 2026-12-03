package com.viscera.api.controller;

import com.viscera.api.dto.FloorDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Last check before a run view leaves the server (GDD FR-S1, NFR-14): the
 * client may only learn what the possessed host believes.
 *
 * <p>Outside a preview or recall ({@code previewTimeLeft > 0}):</p>
 * <ul>
 *   <li>every tile that isn't verified is marked as shimmering, whatever
 *       the service sent, so the response never reveals which believed tiles
 *       are lies;</li>
 *   <li>a hazard that isn't verified is sent as {@code FLOOR}, never as the
 *       hazard itself (GDD D-13).</li>
 * </ul>
 * <p>During a preview or recall the response is sent unchanged.</p>
 */
public final class VisibilityFilter {

    /** Tile types that are hazards; the engine and DTO spellings are both covered. */
    static final Set<String> HAZARDS = Set.of("SPIKES", "SPIKE", "POISON_VENT", "DEEP_WATER");

    private VisibilityFilter() {
    }

    /**
     * Applies the rules to a response.
     *
     * @param response the response built by the run service; not changed
     * @return a response that is safe to send to the client
     */
    public static RunResponse apply(RunResponse response) {
        if (response == null || response.getFloor() == null || response.getPreviewTimeLeft() > 0) {
            return response;
        }
        FloorDto floor = response.getFloor();
        List<TileDto> safe = new ArrayList<>();
        if (floor.getTiles() != null) {
            for (TileDto tile : floor.getTiles()) {
                safe.add(safeTile(tile));
            }
        }
        FloorDto filteredFloor = new FloorDto(floor.getWidth(), floor.getHeight(), safe);
        filteredFloor.setTheme(floor.getTheme());
        RunResponse copy = new RunResponse(response.getRunId(), response.getFloorNumber(), response.getSectionIndex(),
                response.getPreviewTimeLeft(), response.getTrustScore(), response.getTurnCount(),
                filteredFloor, response.getVisibleEntities(),
                response.getEventLog(), response.isFloorComplete(), response.isGameOver());
        copy.setParTurns(response.getParTurns());
        copy.setRecallsRemaining(response.getRecallsRemaining());
        copy.setLiesCaught(response.getLiesCaught());
        copy.setPossessedHostId(response.getPossessedHostId());
        copy.setAbilityCooldown(response.getAbilityCooldown());
        copy.setSeed(response.getSeed());
        return copy;
    }

    private static TileDto safeTile(TileDto tile) {
        if (tile.isVerified()) {
            return new TileDto(tile.getX(), tile.getY(), tile.getVisualType(), false, true);
        }
        String type = tile.getVisualType();
        if (type != null && HAZARDS.contains(type.toUpperCase(Locale.ROOT))) {
            type = "FLOOR";
        }
        // the flag the service sent is ignored on purpose: if only lies shimmered,
        // the player could read the lies straight off the screen
        return new TileDto(tile.getX(), tile.getY(), type, true, false);
    }
}
