# Game audio

## Setup

Extract the team's audio.zip so audio/background and audio/mainGame are directly below src/main/resources. Run `python tools/prepare-audio.py <ffmpeg-executable>` to prepare bounded, faded mono PCM WAV files under audio/playback. Originals remain unchanged; prepared effects take precedence. The script also re-encodes music as standard MP3 streams without source tags under audio/playback/background; these take precedence over originals because the originals intermittently timed out in JavaFX. Maven copies these resources into the game at build time. No build dependency or server change is needed.

Music streams through one MediaPlayer. Short effects are cached AudioClips; repeated playback of the same still-playing clip is suppressed. Missing core effects use the earlier synthesized fallback. Missing optional effects are silent. A decoder failure disables only that optional cue or music track. Master and music volume changes reach the active music within 100 ms; zero master/effects volume stops effects. Effects use their volume at trigger time.

Settings saves, imports, exports, resets and copies include audio.music. Old settings use the usual default. Gameplay pause pauses music; returning to menus or summaries replaces it. Application exit disposes the player and stops clips.

## Music

| Context | Track |
| --- | --- |
| Menu, profiles, tutorial, settings, leaderboard, admin, compendium | bgm_main_menu |
| Hospital, ruins and other early themes | bgm_shallow_caverns |
| Factory | bgm_industrial_guts |
| Forest and monster home | bgm_deep_sanctum |
| Final campaign floor | bgm_warden_encounter |
| Run summary | bgm_summary_ambient |

## Effects

Existing turn priority preserves death, floor completion, lies, possession, kills and damage over footsteps. A wait does not make a step sound. Steps use heavy/light/Bat/parasite sounds according to the current host. Prepared footstep clips last at most 160 ms.

Additional confirmed events use eject, host collapse, ability, recall, preview countdown/end, relic acquisition, victory and UI selection cues. Guard/Scout choose their named ability clips; Miner shares Shockwave, Diver and Ghost share Echo until dedicated recordings are supplied. Visible announced attack tiles produce a telegraph ping on a newly observed telegraph. Hazard damage cues require both damage and a verified hazard on the player's tile.

## Reserved cues

The pack includes more detail than the current client response exposes. Enemy-specific attacks, Warden summon/enrage/suppression, poison-cloud versus vent damage, exact trust changes and passive drain are retained but not guessed from unrelated animations or free-text logs. They need explicit view events to play precisely. Generic telegraph, impact and death cues cover the available outcomes. Rejected run requests use ui_error_buzz. UI hover/cancel/tab and alternate host hurt clips are retained for later targeted hooks; ordinary button activation currently uses ui_select.

## Listening check

1. Open the menu and change master/music/effects sliders separately; confirm music mute, settings reset and import.
2. Start a run, move, wait, collide with a wall, possess, use an ability, recall and catch a lie.
3. Check visible telegraphs and verified hazard damage. Pause/resume, leave the run, and open a summary.
4. Repeat in reduced motion and high contrast; sound should remain available.
5. Close the game: no music or effects should continue.

Automated regression checks cover settings persistence and existing sound priorities. Native media loading is checked separately from listening; it cannot establish loudness or artistic suitability.

## Validation

With the current team artwork installed, Maven verify passed 723 tests with no failures, errors or skips. Native JavaFX loading passed for all six prepared music tracks and 60 prepared effects. An automated game-window check verified menu and real Quick Play rendering, music routing, master/music volume multiplication, pause/resume and live mute using a disposable profile directory and database. Listening balance is a separate manual check.
