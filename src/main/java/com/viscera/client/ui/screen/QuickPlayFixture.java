package com.viscera.client.ui.screen;

/**
 * The map used by Quick Play until the client is connected to the server.
 *
 * <p>Symbols: {@code #} wall, {@code .} floor, {@code E} exit, {@code ^} spikes,
 * {@code ~} deep water, {@code v} poison vent, all verified. {@code b} is
 * floor the host only believes in, {@code L} is a lie (believed floor that is
 * really a wall), and {@code ?} is a believed hazard that is really spikes.
 * Spaces are unknown.</p>
 */
final class QuickPlayFixture {
    static final int WIDTH = 36;
    static final int HEIGHT = 24;
    /** Where the section is placed on the floor. */
    static final int OFFSET_X = 5;
    static final int OFFSET_Y = 7;
    static final int GUARD_X = 16;
    static final int GUARD_Y = 11;
    static final int CRAWLER_X = 19;
    static final int CRAWLER_Y = 12;
    static final int MEDIC_X = 10;
    static final int MEDIC_Y = 12;

    static final String[] SECTION = {
        "    #########",
        "   ##.......####",
        " ###....~~.L...#######",
        " #..^...~~...........#",
        " #......##.....bbb...#",
        " #.............b?b...E",
        " ###..v........bLb...#",
        "   #.....####........#",
        "   #######  ##########"
    };

    private QuickPlayFixture() { }
}
