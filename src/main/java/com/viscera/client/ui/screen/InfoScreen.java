package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.render.GameArt;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Compendium / Info screen showing the Parasite, all Hosts, and all Enemies
 * alongside their sprite, HP, map knowledge %, cooldown, and ability description.
 */
public final class InfoScreen implements Screen {

    private record Entry(GameArt art, String name, String role, String hp, String knowledge, String cooldown,
                         String abilityTitle, String description) {
    }

    private static final List<Entry> PARASITE_ENTRIES = List.of(
            new Entry(GameArt.PARASITE, "Parasite", "Player Form", "8 Turns (Hostless)", "N/A", "N/A",
                    "Possess & Eject",
                    "Walk into any living Host to possess it. Survives at most 8 turns without a host. "
                            + "Catch 2 lies on a host to unlock manual Eject.")
    );

    private static final List<Entry> HOST_ENTRIES = List.of(
            new Entry(GameArt.GUARD, "Guard", "Host · Floor 1+", "60 HP", "70% Knowledge", "Cooldown: 5 turns",
                    "Brace · Drain 1/turn",
                    "Halves incoming damage for 2 turns. Heavy footsteps increase enemy detection by 20%."),
            new Entry(GameArt.MEDIC, "Medic", "Host · Floor 1+", "40 HP", "75% Knowledge", "Cooldown: 6 turns",
                    "Mend · Drain 2/turn",
                    "Restores 5 HP to the host body. Sluggish pace with a 6-turn cooldown."),
            new Entry(GameArt.BAT, "Bat", "Host · Floor 2+", "36 HP", "80% Knowledge", "Cooldown: 5 turns",
                    "Echo · 1 HP / 2 moves",
                    "Emits sonar revealing tiles in radius 5. Moving 2 tiles costs 1 life. Hazard damage doubled."),
            new Entry(GameArt.MINER, "Miner", "Host · Floor 2+", "52 HP", "81% Knowledge", "Cooldown: 3 turns",
                    "Seismic Slam · Drain 1/turn",
                    "Slams the drill into the ground, dealing 10 AoE damage across the surrounding 3x3 tiles."),
            new Entry(GameArt.DIVER, "Diver", "Host · Floor 3+", "56 HP", "90% Knowledge", "Cooldown: 3 turns",
                    "Hydro Blast & Waterwalk · Drain 1/turn",
                    "Passive Waterwalk: safely crosses Deep Water hazards. Active Hydro Blast deals 10 damage "
                            + "and knocks enemies back within range 3."),
            new Entry(GameArt.SCOUT, "Scout", "Host · Floor 3+", "30 HP", "90% Knowledge", "Cooldown: 7 turns",
                    "Flare · 1 HP / 3 moves",
                    "Launches a high-altitude flare revealing a large area (radius 8). Moving 3 tiles costs 1 life."),
            new Entry(GameArt.GHOST, "Ghost", "Host · Floor 4+", "32 HP", "85% Knowledge", "Cooldown: 4 turns",
                    "Phase · Drain 1/turn",
                    "Grants 3 Phase charges to pass through 3 walls, bypass 3 hazards, or evade 3 enemy attacks.")
    );

    private static final List<Entry> ENEMY_ENTRIES = List.of(
            new Entry(GameArt.CRAWLER, "Crawler", "Enemy · Floor 1+", "20 HP", "Range: 3 tiles", "Ability: Every 3 turns",
                    "Swarm Bite",
                    "Patrols corridors and chases when alerted. Strikes from up to 3 tiles away (blocked by walls)."),
            new Entry(GameArt.SENTRY, "Sentry", "Enemy · Floor 1+", "28 HP", "Range: 3 tiles", "Ability: Every 3 turns",
                    "Laser Sweep",
                    "Rotating watcher that locks onto nearby targets and fires from up to 3 tiles away (blocked by walls)."),
            new Entry(GameArt.BOMBER, "Bomber", "Enemy · Floor 2+", "16 HP", "Range: 3 tiles", "Ability: Every 3 turns",
                    "Volatile Blast",
                    "Rushes targets and detonates in a 3x3 area on contact or death. Attacks up to 3 tiles away (blocked by walls)."),
            new Entry(GameArt.LEECH, "Leech", "Enemy · Floor 2+", "24 HP", "Range: 3 tiles", "Ability: Every 3 turns",
                    "Life Siphon",
                    "Every 3 turns drains HP from the player and heals itself for the damage dealt within 3 tiles (blocked by walls)."),
            new Entry(GameArt.SPITTER, "Spitter", "Enemy · Floor 3+", "26 HP", "Range: 3 tiles", "Ability: Every 3 turns",
                    "Acid Spit (AoE)",
                    "Every 3 turns coats neighboring tiles with acid hazards that damage anyone stepping on them."),
            new Entry(GameArt.HUNTER, "Hunter", "Enemy · Floor 3+", "36 HP", "Range: 3 tiles", "Ability: Every 3 turns",
                    "Savage Lunge",
                    "Relentless tracker that enrages below half HP and attacks from 3 tiles away (blocked by walls)."),
            new Entry(GameArt.TANK, "Tank", "Enemy · Floor 4+", "60 HP", "Range: 3 tiles", "Ability: Every 3 turns",
                    "Heavy Cannon",
                    "Heavily armored mech that fires a high-damage Heavy Cannon shot every 3 turns within 3 tiles (blocked by walls)."),
            new Entry(GameArt.WARDEN, "The Warden", "Boss · Floor 5", "120 HP", "Range: 5 tiles", "Ability: Every 5 turns",
                    "Warden's Decree",
                    "Floor 5 Boss. Attacks within 5 tiles (blocked by walls), summons a random enemy 4 tiles from your host every 5 turns while in range, and enters frenzy as HP drops.")
    );

    private final Page root;

    public InfoScreen(ScreenManager screens) {
        root = new Page("Compendium", "Entities & Abilities",
                "All Parasite, Host, and Enemy stats, map knowledge, cooldowns, and abilities. All hosts attack up to 3 tiles (blocked by walls).",
                screens::back);

        VBox content = new VBox(18,
                section("Parasite", PARASITE_ENTRIES),
                section("Hosts", HOST_ENTRIES),
                section("Enemies", ENEMY_ENTRIES));
        content.setPadding(new Insets(0, 8, 12, 0));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        root.body(scroll);
    }

    private VBox section(String title, List<Entry> entries) {
        FlowPane grid = new FlowPane(12, 12);
        for (Entry e : entries) {
            grid.getChildren().add(card(e));
        }
        return new VBox(8, Page.section(title), Page.rule(), grid);
    }

    private VBox card(Entry entry) {
        ImageView sprite = new ImageView(entry.art().load());
        sprite.setFitWidth(72);
        sprite.setFitHeight(72);
        sprite.setPreserveRatio(true);
        sprite.setSmooth(true);
        StackPane portrait = new StackPane(sprite);
        portrait.setMinSize(80, 80);
        portrait.setMaxSize(80, 80);
        portrait.setStyle("-fx-background-color: rgba(0, 0, 0, 0.35); -fx-background-radius: 6px;");

        Label name = new Label(entry.name());
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Label role = new Label(entry.role());
        role.getStyleClass().add(Theme.HINT_CLASS);

        Label hpChip = chip(entry.hp());
        Label knowChip = chip(entry.knowledge());
        Label cdChip = chip(entry.cooldown());
        FlowPane chips = new FlowPane(6, 4, hpChip, knowChip, cdChip);

        Label ability = new Label(entry.abilityTitle());
        ability.setStyle("-fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";");
        Label desc = new Label(entry.description());
        desc.setWrapText(true);
        desc.getStyleClass().add(Theme.DIM_CLASS);
        desc.setMaxWidth(260);

        VBox text = new VBox(5, name, role, chips, ability, desc);
        HBox row = new HBox(12, portrait, text);
        row.setAlignment(Pos.TOP_LEFT);

        VBox card = Page.card(8, row);
        card.setPrefWidth(380);
        card.setMinWidth(340);
        card.setMaxWidth(400);
        return card;
    }

    private static Label chip(String text) {
        Label l = new Label(text);
        l.getStyleClass().add(Theme.CHIP_CLASS);
        return l;
    }

    @Override
    public Parent root() {
        return root;
    }
}
