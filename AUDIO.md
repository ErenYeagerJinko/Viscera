# Game audio

## Setup

Extract the team's audio.zip so audio/background and audio/mainGame are directly below src/main/resources. Run the game normally with Maven or the IDE. JavaFX reads the original MP3 and WAV files directly; no Python, FFmpeg, conversion step or extra library is required. Audio binaries follow the existing external asset-pack workflow.

Music streams through one MediaPlayer. Short effects use cached AudioClips and JavaFX timers to limit each cue's playback length (160 ms for footsteps, 120 ms for UI/ticks, up to 3 seconds for stingers). Stop timers are cancelled on screen changes and exit. Original audio is never rewritten. The two OGG recordings are retained but not passed to JavaFX: parasite movement uses the existing Java-generated step fallback, and water damage uses the supplied water_splash MP3.

Settings includes a Soundtrack selector with Automatic plus all six music tracks, displayed with readable titles. Selection applies within 100 ms and is saved immediately. A chosen track stays selected across screens/floors; Automatic restores context-based selection. Reset, import, export and copy preserve the choice correctly; old or invalid settings use Automatic. Master and music volume changes also apply live. Playback pauses with gameplay and is disposed on exit.

If a native music load errors or does not become ready within 10 seconds, the player retries once without blocking the UI. A second failure logs the track and leaves music silent; other tracks and game effects remain available.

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

Existing turn priority preserves death, floor completion, lies, possession, kills and damage over footsteps. A wait does not make a step sound. Steps use heavy/light/Bat/parasite sounds according to the current host. Footstep playback is limited to 160 ms in Java.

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

Regression tests cover settings persistence, selection overrides, legacy/invalid settings and bounded effect durations. Native checks use only the original archive files, including live soundtrack changes, pause/resume and volume. Listening balance remains a separate manual check.
