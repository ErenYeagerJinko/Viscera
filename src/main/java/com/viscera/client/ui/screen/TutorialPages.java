package com.viscera.client.ui.screen;

import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;

import java.util.List;

/**
 * The text of the tutorial, one page per rule. Kept apart from the screen so
 * it can be checked without starting JavaFX.
 */
final class TutorialPages {

    /**
     * One tutorial page.
     *
     * @param title heading
     * @param body  explanation, may contain several paragraphs separated by blank lines
     */
    record Page(String title, String body) {
    }

    private TutorialPages() {
    }

    /**
     * All pages in reading order. The controls page shows the given key bindings.
     *
     * @param keys current key bindings
     * @return the pages
     */
    static List<Page> pages(KeyBindingConfig keys) {
        return List.of(
                new Page("You are the parasite",
                        "You can't survive on your own. You live inside a host — Guard, Medic, Bat, Miner, "
                                + "Diver, Scout, or Ghost — and see the world through its eyes.\n\n"
                                + "Get through five floors, with the Warden waiting on Floor 5. Every floor has "
                                + "four or more sections and one exit."),
                new Page("Your host's memory can be wrong",
                        "The map shows what your host believes, not always what is true.\n\n"
                                + "Shimmering tiles are only believed. Solid tiles are verified: you have stood "
                                + "on them or seen the truth. A \"?\" marks a spot your host thinks might be "
                                + "dangerous. It could be spikes, a poison vent, deep water, or nothing."),
                new Page("Previews and recall",
                        "When you enter a section you get a short look at its true layout: 5 seconds for the "
                                + "first section, then 4, 3 and 2. Memorise it.\n\n"
                                + "You also have 2 recalls per floor. A recall shows the true map of your section "
                                + "for 2 seconds and doesn't use a turn."),
                new Page("Catching lies",
                        "If you walk into a tile your host said was floor and it turns out to be a wall, you have "
                                + "caught a lie. It costs you the turn and 10 trust.\n\n"
                                + "Trust runs from 0 to 100. At 0 your host throws you out."),
                new Page("Changing hosts",
                        "Each host loses a little life every turn. After you catch 2 lies in a host, you can "
                                + "eject.\n\n"
                                + "Without a host you only have 8 turns. Move into another host to take it over: "
                                + "you gain 20 trust and start fresh. If your host dies, you are ejected."),
                new Page("Enemies",
                        "Enemies always show what they will do next: a mark on the tile they will move to or "
                                + "attack. Most enemies attack up to 3 tiles away (blocked by walls) — step behind a "
                                + "wall or out of range to dodge.\n\n"
                                + "Attack hits the nearest enemy within 3 tiles (blocked by walls). "
                                + "Each host has an ability with a cooldown shown on the HUD "
                                + "(for example, Scout's Flare reveals an 8-tile radius on a 7-turn cooldown)."),
                new Page("Controls",
                        "Move: " + keys.describe(GameAction.MOVE_UP) + ", " + keys.describe(GameAction.MOVE_LEFT)
                                + ", " + keys.describe(GameAction.MOVE_DOWN) + ", "
                                + keys.describe(GameAction.MOVE_RIGHT) + "\n"
                                + "Skip turn: " + keys.describe(GameAction.SKIP) + "\n"
                                + "Attack: " + keys.describe(GameAction.ATTACK) + "\n"
                                + "Ability: " + keys.describe(GameAction.ABILITY) + "\n"
                                + "Eject: " + keys.describe(GameAction.EJECT) + "\n"
                                + "Recall: " + keys.describe(GameAction.RECALL) + "\n"
                                + "Pause: Esc\n\n"
                                + "With the mouse: click a tile next to you to move, click an enemy to attack, or "
                                + "use the arrow pad and the buttons beside the map. Keys can be changed in Settings."),
                new Page("Score",
                        "Each floor is worth 500 points, plus 2 for every point of host life left and 3 for "
                                + "every turn under par, minus 15 for every lie you caught.\n\n"
                                + "After each floor you choose 1 of 3 relics. Good luck."));
    }
}
