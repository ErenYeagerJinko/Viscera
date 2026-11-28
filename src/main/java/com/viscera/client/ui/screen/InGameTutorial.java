package com.viscera.client.ui.screen;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Progressive, non-blocking in-game tutorial state machine. Surfaces one short
 * tip at a time as the player encounters each core mechanic, numbered
 * sequentially in the order encountered, and auto-completes each tip once the
 * player acts on it.
 */
public final class InGameTutorial {

    /** Ordered milestone tips shown during a run. */
    public enum Step {
        /** The first section preview: memorise the true layout. */
        SECTION_PREVIEW,
        /** The run starts hostless: walk into the nearby host. */
        HOSTLESS_START,
        /** Inside a host: memories may lie and life drains. */
        FIRST_HOST,
        /** An enemy is in view: read its next-move marker. */
        ENEMY_TELEGRAPH,
        /** The host's ability is ready while an enemy is near. */
        ABILITY_READY,
        /** The first false memory has been exposed. */
        LIE_CAUGHT,
        /** The host is running low: change bodies. */
        SWAP_HOST
    }

    /**
     * A tip ready to display to the player.
     *
     * @param step    which milestone triggered
     * @param number  sequential 1-based tip number in the order shown
     * @param total   total number of milestones
     * @param title   concise heading
     * @param body    1–2 sentence actionable explanation
     * @param keyHint optional keybind chip (e.g. {@code "F · Attack"}), or {@code null}
     */
    public record Tip(Step step, int number, int total, String title, String body, String keyHint) {
    }

    /**
     * Snapshot of the current turn used to decide whether a new tip should appear
     * or whether the active tip has been completed.
     *
     * @param showingTrueMap true while a preview or recall is active
     * @param hostless       true when the parasite has no host
     * @param life           current host life or hostless turns left
     * @param ejectUnlocked  true when manual eject is unlocked
     * @param lieCaught      true if a lie was just caught this turn
     * @param enemyVisible   true if an enemy is currently visible
     * @param abilityName    active host ability name, or null
     * @param abilityReady   true if ability cooldown is 0
     * @param attackKey      key label for attack
     * @param abilityKey     key label for ability
     * @param recallKey      key label for recall
     * @param ejectKey       key label for eject
     */
    public record Context(boolean showingTrueMap, boolean hostless, int life, boolean ejectUnlocked,
                          boolean lieCaught, boolean enemyVisible, String abilityName, boolean abilityReady,
                          String attackKey, String abilityKey, String recallKey, String ejectKey) {
    }

    private final Set<Step> seen = EnumSet.noneOf(Step.class);

    /** Creates a guide with no tips shown yet. */
    public InGameTutorial() {
    }

    private boolean disabled;
    private Tip active;
    private int activeUpdates;

    /**
     * Evaluates the current game context and returns the tip that should be shown
     * right now, or {@code null} if nothing should be shown.
     *
     * @param ctx current turn context
     * @return active tip, or {@code null}
     */
    public Tip update(Context ctx) {
        Objects.requireNonNull(ctx, "context");
        if (disabled) {
            return null;
        }

        if (active != null) {
            activeUpdates++;
            if (isCompleted(active.step(), ctx)) {
                active = null;
                activeUpdates = 0;
            }
        }

        int total = Step.values().length;

        if (ctx.showingTrueMap() && seen.add(Step.SECTION_PREVIEW)) {
            return activate(new Tip(Step.SECTION_PREVIEW, seen.size(), total, "Memorise the Layout",
                    "You get a brief look at the true floor before your host's memory takes over. Spot the teal Exit Arch.",
                    null));
        }

        if (!ctx.showingTrueMap() && ctx.hostless() && seen.add(Step.HOSTLESS_START)) {
            return activate(new Tip(Step.HOSTLESS_START, seen.size(), total, "Possess a Host",
                    "You only survive 5 turns without a body. Walk straight into the nearby Guard or follow the gold Host arrow.",
                    "WASD / Arrows · Move"));
        }

        if (!ctx.showingTrueMap() && ctx.lieCaught() && seen.add(Step.LIE_CAUGHT)) {
            return activate(new Tip(Step.LIE_CAUGHT, seen.size(), total, "False Memory Caught",
                    "Your host misremembered that tile (-10 Trust). Catch 2 lies to unlock Eject, or Recall to see true terrain.",
                    key(ctx.recallKey(), "R") + " · Recall   |   " + key(ctx.ejectKey(), "Q") + " · Eject"));
        }

        if (!ctx.showingTrueMap() && ctx.enemyVisible() && seen.add(Step.ENEMY_TELEGRAPH)) {
            return activate(new Tip(Step.ENEMY_TELEGRAPH, seen.size(), total, "Watch Enemy Marks",
                    "Red squares mark where an enemy will strike next turn — step off to dodge, or bump into it to attack.",
                    key(ctx.attackKey(), "F") + " · Attack"));
        }

        if (!ctx.showingTrueMap() && !ctx.hostless() && (ctx.life() <= 8 || ctx.ejectUnlocked())
                && seen.add(Step.SWAP_HOST)) {
            return activate(new Tip(Step.SWAP_HOST, seen.size(), total, "Swap Bodies to Survive",
                    "Before your host runs out of life or Trust hits 0, walk into another host to jump in. A host you have never used restores 20 Trust.",
                    "WASD / Arrows · Walk into a host"));
        }

        if (!ctx.showingTrueMap() && !ctx.hostless() && seen.add(Step.FIRST_HOST)) {
            return activate(new Tip(Step.FIRST_HOST, seen.size(), total, "Host Memory & Life Drain",
                    "Faded shimmering tiles are host memory and may lie — walk close to verify them. Your host loses life each turn, so head for the Exit.",
                    null));
        }

        if (!ctx.showingTrueMap() && !ctx.hostless() && ctx.enemyVisible()
                && ctx.abilityReady() && ctx.abilityName() != null && seen.add(Step.ABILITY_READY)) {
            return activate(new Tip(Step.ABILITY_READY, seen.size(), total, "Use Your Host's Skill",
                    "Trigger " + ctx.abilityName() + " whenever its cooldown is ready to gain an edge in combat.",
                    key(ctx.abilityKey(), "E") + " · " + ctx.abilityName()));
        }

        return active;
    }

    private Tip activate(Tip tip) {
        active = tip;
        activeUpdates = 0;
        return active;
    }

    private boolean isCompleted(Step step, Context ctx) {
        return switch (step) {
            case SECTION_PREVIEW -> !ctx.showingTrueMap();
            case HOSTLESS_START -> !ctx.hostless();
            case FIRST_HOST -> activeUpdates >= 5;
            case ENEMY_TELEGRAPH -> !ctx.enemyVisible();
            case ABILITY_READY -> !ctx.abilityReady() || !ctx.enemyVisible();
            case LIE_CAUGHT -> ctx.showingTrueMap() || ctx.hostless() || activeUpdates >= 4;
            case SWAP_HOST -> ctx.hostless() || ctx.life() > 10;
        };
    }

    /** Dismisses only the currently displayed tip so the next milestone can still appear later. */
    public void dismissCurrent() {
        active = null;
        activeUpdates = 0;
    }

    /** Permanently hides all remaining tutorial tips for this run. */
    public void disableForRun() {
        disabled = true;
        active = null;
        activeUpdates = 0;
    }

    /**
     * Whether tips have been turned off for this run.
     *
     * @return true once the player hid the guide
     */
    public boolean isDisabled() {
        return disabled;
    }

    private static String key(String k, String fallback) {
        return k == null || k.isBlank() ? fallback : k;
    }
}
