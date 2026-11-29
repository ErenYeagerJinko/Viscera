# Hollow Hosts artwork

Abdul Ahad Shams designed the artwork for Team Yeagerists++. The team distributes it in a separate ZIP for use in this project, along with [manifest.json](src/main/resources/manifest.json) at `src/main/resources/manifest.json`. All paths below are relative to `src/main/resources/`. The PNG artwork stays outside Git. [Team asset pack](https://drive.google.com/file/d/1t99QvQA2KHmSFF6YM-iQZRezZAVpQ1IG/view?usp=sharing)

Extract the pack's `resources/` folder under `src/main/` so the directories below (`backgrounds/`, `character/`, `effects/`, `environment/`, `ui/`) and `manifest.json` land directly inside `src/main/resources/`.

## Characters

| Role | First idle frame | Animation folders |
| --- | --- | --- |
| Parasite | `character/parasite/idle/idle_01.png` | `idle/`, `move_up/`, `move_down/`, `move_left/`, `move_right/`, `exposed/`, `possess/`, `eject/` |
| Hosts (`guard`, `medic`, `bat`, `miner`, `diver`, `scout`, `ghost`) | `character/hosts/<host>/idle/idle_01.png` | `idle/`, `move_up/`, `move_down/`, `move_left/`, `move_right/`, `attack/`, `ability/`, `death/` |
| Enemies (`crawler`, `sentry`, `bomber`, `leech`, `spitter`, `hunter`, `tank`, `boss_warden`) | `character/enemies/<enemy>/idle/idle_01.png` | `idle/`, `move_up/`, `move_down/`, `move_left/`, `move_right/`, `attack/`, `ability/`, `death/` |

Use the lowercase folder name for `<host>` or `<enemy>`. Enemy attack telegraphs use frames from `attack/` (for example `character/enemies/crawler/attack/attack_04.png`) paired with a visible target-tile marker on the map. `CharacterFrames` loads directional and action strips, and `GameArt` selects static/fallback frames.

## Floor Themes & Environment

Six floor themes are supported in `environment/tiles/<theme>/`:

- `hospital` (Campaign Floor 1)
- `factory` (Campaign Floor 2)
- `forest` (Campaign Floor 3)
- `monster_home` (Campaign Floor 4, default custom seed theme)
- `boss_floor` (Campaign Floor 5)
- `ruins` (Quick Play & custom seed option)

| Game element | Artwork in `src/main/resources/` |
| --- | --- |
| Floor variants | `environment/tiles/<theme>/tile_01.png` … `tile_08.png` (variant chosen deterministically per tile) |
| Walls / pillars | `environment/tiles/<theme>/doors/pillar_01.png` |
| Corners & doors / exits | `environment/tiles/<theme>/doors/corner_01.png` … `corner_03.png`, `door_01.png` … `door_04.png` |
| Spikes | `environment/hazards/spikes/` (`spikes_08.png` when extended) |
| Poison gas vent | `environment/hazards/poison_gas_vent/` (`poison_gas_vent_05.png` with gas cloud) |
| Deep water | `environment/hazards/water/<theme>/water_hazard_01.png` |
| Additional hazard art | `environment/hazards/arc_laser_trap/`, `collapsing_floor/`, `dart_trap/` |
| Believed-tile shimmer | `effects/shimmer/<theme>/` |
| Caution / caught-lie burst | `effects/caught_lies/` (`caught_lies_01.png` for unverified hazards) |
| Echo pulse & damage burst | `effects/echo_pulse/`, `effects/take_damage/` |

In the top-down view, each tile occupies 64 × 64 logical pixels (32 × 32 source/mini scale). Unknown tiles are dark. Unverified believed tiles shimmer using `effects/shimmer/<theme>/`, and unverified hazards render as caution markers (`effects/caught_lies/caught_lies_01.png`) until verified by proximity, step, or ability (`Echo` / `Flare`). `MapGlyph` draws colour-blind / high-contrast symbols in JavaFX.

## UI & Backgrounds

| Use | Artwork in `src/main/resources/` |
| --- | --- |
| UI button states & themes | `ui/<variant>/` (`base`, `amber`, `crimson`, `cyan`, `magenta`, `slate`) with `idle_01.png`, `hover_01.png`, `pressed_01.png`, `disabled_01.png` |
| Menu & screen backdrops | `backgrounds/main_menu_tree_purple.png`, `main_menu_tree_purples.png`, `main_menu_cave_purple.png`, `main_menu_cave_teal.png` |
| End-of-run backdrops | `backgrounds/run_summary_forest.png`, `backgrounds/game_over_cave_monster.png`, `backgrounds/game_over_kneeling.png` |

## Sound

The team supplied `audio.zip` separately. Extract its `audio/` directory into `src/main/resources/`. The original 66 files are preserved locally; their source/licence information is whatever accompanies the team's distribution (the ZIP has no licence document). Audio binaries remain outside Git like the artwork.

Run `python tools/prepare-audio.py <path-to-ffmpeg>` after extraction. This creates bounded, faded PCM WAV playback copies of all effects under audio/playback, including the two OGG files and short footsteps. The original files are retained. JavaFX loads the prepared WAV when available. See [AUDIO.md](AUDIO.md) for playback and event mappings.
