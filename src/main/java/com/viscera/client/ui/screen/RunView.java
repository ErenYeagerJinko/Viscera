package com.viscera.client.ui.screen;

import com.viscera.client.ui.input.InputContext;
import com.viscera.client.ui.input.PlayerIntent;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.render.TopDownRenderer.Cell;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * A run as the game screen sees it: the map to draw, the characters, the
 * HUD values, and a way to send the player's input. The practice floor
 * ({@link QuickPlayRun}) and a run on the game server ({@link ServerRun})
 * both provide it, so the screen doesn't care which one it is showing.
 */
interface RunView {

    /**
     * What happened after one input.
     *
     * @param messages       lines for the message log
     * @param turnTaken      true when the input used a turn
     * @param terrainChanged true when tiles changed, so the map must be redrawn
     * @param lieCaught      true when a lie was caught (show the banner)
     * @param playerHit      true when the player took damage (flash)
     * @param crawlerHit     true when an enemy took damage (flash)
     * @param recall         true when a recall started (show the true map)
     * @param effects        one-off animations to play: deaths, abilities, possessions, ejections
     * @param lifeChanges    damage dealt or taken and life healed, for the floating numbers
     */
    record Outcome(List<String> messages, boolean turnTaken, boolean terrainChanged, boolean lieCaught,
                   boolean playerHit, boolean crawlerHit, boolean recall, List<Effect> effects,
                   List<LifeChange> lifeChanges) {
        /** An outcome with animations but no floating numbers. */
        Outcome(List<String> messages, boolean turnTaken, boolean terrainChanged, boolean lieCaught,
                boolean playerHit, boolean crawlerHit, boolean recall, List<Effect> effects) {
            this(messages, turnTaken, terrainChanged, lieCaught, playerHit, crawlerHit, recall, effects, List.of());
        }

        /** An outcome with no one-off animations. */
        Outcome(List<String> messages, boolean turnTaken, boolean terrainChanged, boolean lieCaught,
                boolean playerHit, boolean crawlerHit, boolean recall) {
            this(messages, turnTaken, terrainChanged, lieCaught, playerHit, crawlerHit, recall, List.of());
        }

        /** Copies the effects. */
        public Outcome {
            effects = List.copyOf(effects);
            lifeChanges = List.copyOf(lifeChanges);
        }
    }

    /**
     * A character's life went up or down this turn, shown as a number floating off its tile.
     *
     * @param x      column
     * @param y      row
     * @param amount the change; negative for damage
     * @param player true for the player's host
     */
    record LifeChange(int x, int y, int amount, boolean player) {
    }

    /**
     * Something that happened this turn and gets its own animation where it happened.
     *
     * @param art   the character whose strip plays
     * @param strip {@code death}, {@code ability}, {@code possess} or {@code eject}
     * @param x     column
     * @param y     row
     */
    record Effect(GameArt art, String strip, int x, int y) {
    }

    /**
     * A visible character for the renderer.
     *
     * @param art      sprite
     * @param x        column
     * @param y        row
     * @param fromX    column before this turn's move, or the same as x
     * @param fromY    row before this turn's move, or the same as y
     * @param targetX  column the actor will attack next turn, or -1
     * @param targetY  row the actor will attack next turn, or -1
     * @param isPlayer true for the player's character
     * @param vacant   true for an empty host body the parasite can possess
     */
    record ActorState(GameArt art, int x, int y, int fromX, int fromY, int targetX, int targetY, boolean isPlayer,
                      boolean vacant, int nextX, int nextY) {
        /** An actor with no announced step. */
        ActorState(GameArt art, int x, int y, int fromX, int fromY, int targetX, int targetY, boolean isPlayer,
                   boolean vacant) {
            this(art, x, y, fromX, fromY, targetX, targetY, isPlayer, vacant, -1, -1);
        }

        /** An actor that isn't an empty host body. */
        ActorState(GameArt art, int x, int y, int fromX, int fromY, int targetX, int targetY, boolean isPlayer) {
            this(art, x, y, fromX, fromY, targetX, targetY, isPlayer, false);
        }

        boolean moved() {
            return x != fromX || y != fromY;
        }
    }

    /** Sends one input; completes on the JavaFX thread with what happened. */
    CompletableFuture<Outcome> play(PlayerIntent intent);

    /** Seconds the current view shows the true map (a preview or recall), 0 for the normal belief view. */
    float previewSeconds();

    /** Asks for the current view again, for example when a preview ends. */
    CompletableFuture<Outcome> refresh();

    /** Lines to start the message log with. */
    List<String> introMessages();

    /** Floor width in tiles. */
    int width();

    /** Floor height in tiles. */
    int height();

    /** Current floor number, starting at 1. */
    int floorNumber();

    /** Current section, 0 to 3. */
    int sectionIndex();

    /** Tiles as the host believes them. */
    List<Cell> beliefCells();

    /** True terrain for a recall, or {@code null} when this run can't show it. */
    List<Cell> trueCells();

    /** Characters to draw, player first. */
    List<ActorState> actors();

    /** What the input mapper needs for this turn. */
    InputContext inputContext();

    /** Host name, or a hostless label. */
    String hostName();

    /** Host life, or hostless turns left. */
    int life();

    /** Maximum of {@link #life()}. */
    int maxLife();

    /** True while the parasite has no host. */
    boolean hostless();

    /**
     * Empty hosts the player has seen on this floor, at the tile each was last seen, so a
     * hostless parasite can be pointed at one.
     *
     * @return {column, row} for each, nearest not first
     */
    default List<int[]> rememberedHosts() {
        return List.of();
    }

    /**
     * How the run ended, once it is over, for the game-over screen.
     *
     * @return the ending; {@link LogText.Ending#OTHER} when not known
     */
    default LogText.Ending ending() {
        return LogText.Ending.OTHER;
    }

    /** Trust, 0 to 100. */
    int trust();

    /** Turns taken on this floor. */
    int turn();

    /** Par for this floor, or 0 if unknown. */
    int par();

    /** Recalls left, or -1 if unknown. */
    int recalls();

    /** Lies caught on the current host. */
    int lies();

    /** Lies needed before eject unlocks. */
    int liesToEject();

    /** True when eject can be used. */
    boolean ejectUnlocked();

    /** The host's ability, or {@code null}. */
    String abilityName();

    /** Moves until the ability is ready, 0 when ready. */
    int cooldown();

    /** Nearest visible enemy's name, or {@code null}. */
    String enemyName();

    /** That enemy's hit points. */
    int enemyHp();

    /** That enemy's maximum hit points. */
    int enemyMaxHp();

    /** Player column. */
    int playerX();

    /** Player row. */
    int playerY();

    /** True when the floor was just cleared. */
    boolean floorComplete();

    /** True when the run is over. */
    boolean gameOver();

    /** Host life when the floor was cleared, 0 while hostless. */
    int hostLifeLeft();

    /** Lies caught on this floor. */
    int floorLies();

    /** Hosts possessed so far, in order. */
    List<String> hostsUsed();

    /** Visual tile theme for the current floor. */
    default String floorTheme() {
        return "hospital";
    }
}
