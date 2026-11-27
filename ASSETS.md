# Hollow Hosts artwork

Abdul Ahad Shams designed the artwork for Team Yeagerists++. The team distributes it in a separate ZIP for use in this project. The pack contains 2,409 PNGs and a manifest. It includes no separate public licence. [Team asset pack](https://drive.google.com/file/d/1U09mkOLSNE4HzfgZOAB-xaffeJI0qS_C/view?usp=sharing)

Extract the ZIP's `resources/` folder under `src/main/`. The manifest should land at `src/main/resources/manifest.json`. All paths below are relative to that resource directory. The artwork stays outside Git.

On Windows, double-click `review-art.cmd` in the project root. It uses JDK 21 and the project's JavaFX dependencies in the local Maven repository. From an IDE, run `com.viscera.client.ui.render.AssetPreview` with the test classpath.

Select a sprite from the dungeon or browse **Hosts**, **Enemies**, and **Terrain**. The inspector shows the selection enlarged and at 32 px. Switch between **Idle**, **Wind-up**, and **Impact** to compare a mocked enemy attack one pose at a time. **Play idle** loops a character's idle frames. **32 px tiles** sets the map to gameplay size, and **High contrast** displays the shape-coded view.

## Characters

| Role | First idle frame | Other artwork |
| --- | --- | --- |
| Parasite | `characters/parasite/idle/idle_00.png` | Directional movement, exposed, possess and eject |
| Guard, Bat, Scout, Medic | `characters/hosts/<host>/idle/idle_00.png` | Move, ability and death |
| Crawler, Sentry, Bomber, Hunter, Warden | `characters/enemies/<enemy>/idle/idle_00.png` | Each has a `telegraph/` sequence. The attack study pairs a wind-up frame with a frame from the enemy's attack sequence. |

Use the lowercase name for `<host>` or `<enemy>`. A telegraph frame shows the enemy winding up. Its targeted tiles also need a visible marker on the map.

## Map

| Game element | Artwork in the pack |
| --- | --- |
| Floor and walls | `environment/tiles/floor/`, `environment/tiles/wall/`, `environment/tiles/corners_edges/` |
| Entrance and exit | `environment/tiles/entrance_exit/entrance_exit_01.png` (open arch), `entrance_exit_02.png` (barred arch, same folder) |
| Spikes | `environment/hazards/spikes/` |
| Poison vent | `environment/hazards/gas_vent/` |
| Deep water | `environment/tiles/water/water_tile/` and the surrounding water edge and corner folders |
| Believed tiles | `environment/tiles/unknown_shimmer/` |
| Caution marker | Question-mark diamond from `hud-and-ui/hud-and-ui_colourblind-safe-icon-variants.png`, top row, second column |

In the top-down view, each tile occupies 32 × 32 logical pixels. Unknown tiles are dark. Only verified hazards use their specific artwork. An unverified tile can show plain floor or a dashed diamond with a question mark. Keep that distinction in high contrast and reduced motion.

`GameArt` selects the pack frames and crops padded idle sprites. `MapGlyph` draws the high-contrast symbols in JavaFX using the shapes from GDD Appendix D.

## Relics and UI

| Use | Artwork in the pack |
| --- | --- |
| Relic icons and choice frames | `items/relics/relic_1.png` through `relic_6.png`, with frames in `items/relic_frames/` |
| HUD and controls | `hud-and-ui/`, including the life bar, trust gauge, recall counter, D-pad and ability icons |
| Accessibility references | `hud-and-ui/hud-and-ui_colourblind-safe-icon-variants.png` and `hud-and-ui/hud-and-ui_reduced-motion-static-variants.png` |
| Menu and end screens | `backgrounds/`, including main menu, game over and run summary images |

The UI uses this assignment for the six numbered icons. The pack manifest groups them as six frames; the names are the engine's relics (`RelicType`), which the relic picker offers. The first, second, fifth and sixth matches follow the artwork closely. The skull and chalice assignments are provisional visual choices.

| File in `items/relics/` | Relic | Visual cue |
| --- | --- | --- |
| `relic_1.png` | Viral Symbiosis | Living heart intertwined with tendrils |
| `relic_2.png` | Chrono Anchor | Mechanical pocket watch |
| `relic_3.png` | Phantom Stride | Spectral skull with glowing eyes |
| `relic_4.png` | Sensory Web | Purple chalice, assigned by elimination |
| `relic_5.png` | Iron Plating | Armoured metal gauntlet |
| `relic_6.png` | Lie Detector Optic | Mechanical eye with cables |

## Sound

The game ships no audio files. `com.viscera.client.ui.audio.SoundEffects` synthesises its short effects (steps, hits, possession, caught lies, previews, floor clear, death) in code when they are first played, so there is nothing to download or license. They play at the master volume times the effects volume from Settings.
