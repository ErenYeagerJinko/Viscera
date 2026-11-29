<div align="center">

# Viscera: Hollow Hosts

**A turn-based stealth roguelike in which the map itself cannot be trusted.**

You play a parasite that survives by possessing bodies. Every body remembers the dungeon differently, and some of those memories are wrong.

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](#getting-started)
[![JavaFX](https://img.shields.io/badge/JavaFX-21-1F6FEB)](#technology)
[![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)](#getting-started)
[![Tests](https://img.shields.io/badge/tests-721%20passing-2EA44F)](#testing)
[![Platform](https://img.shields.io/badge/platform-desktop-555555)](#getting-started)

<img src="docs/screenshots/gameplay-isometric.png" alt="Isometric view: a Guard's false memory is exposed and Trust drops" width="900"/>

</div>

---

## Contents

- [Overview](#overview)
- [Features](#features)
- [Screenshots](#screenshots)
- [How the game works](#how-the-game-works)
- [Getting started](#getting-started)
- [Controls](#controls)
- [Architecture](#architecture)
- [Technology](#technology)
- [Project structure](#project-structure)
- [Testing](#testing)
- [Team](#team)

---

## Overview

Most roguelikes hide the map under fog of war, but whatever the player does see is true. *Viscera* drops that guarantee.

The player controls a parasite that cannot survive on its own. It moves through the dungeon inside **hosts** (`Guard`, `Medic`, `Bat`, `Miner`, `Diver`, `Scout`, `Ghost`), and each host carries its own **memory of the floor**. Those memories are partly wrong: an open corridor may be solid rock, a wall may hide a shortcut, plain floor may be spikes. The true map is shown only for a few seconds as each section is entered. After that, the player navigates by someone else's memory, exposes its lies one step at a time, and decides when a host is no longer worth trusting.

The game runs as a desktop application with an embedded local server. The client receives only what the current host believes, so the true layout cannot be read from the client.

---

## Features

- **Unreliable belief maps.** Each host remembers its home area well and distant areas poorly. Wrong memories are plausible (fake corridors, hidden shortcuts, masked hazards, even a fake exit) and appear in readable patches rather than as noise.
- **Possession and survival.** Hosts lose life every turn. Walking into another body takes it over; without a body the parasite has five turns to live.
- **Trust.** Each exposed lie costs Trust. A host that runs out of Trust throws the parasite out.
- **Section previews and recalls.** Each section's true layout is shown for 5, 4, 3 and then 2 seconds, and can be recalled twice per floor.
- **Telegraphed enemies.** Every enemy shows the tile it will move to or strike next.
- **Relics.** After each floor the player chooses one of three relics that change the rules for the rest of the run.
- **Deterministic seeds.** Every run is generated from a 64-bit seed; the same seed always produces the same floors.
- **Two views.** Top-down by default, with a 2.5D isometric view available in Settings.
- **In-game guide.** Short, context-aware tips introduce each mechanic the first time it matters, and can be switched off.
- **Accessibility.** High-contrast mode, reduced motion, shape-coded glyphs, fully rebindable keys, and play by keyboard, mouse or both.
- **Persistence.** Player profiles, settings, saved runs, run history and a local leaderboard.

---

## Screenshots

<table>
<tr>
<td width="50%"><img src="docs/screenshots/section-preview.png" alt="Section preview showing the true layout, with an in-game guide tip"/></td>
<td width="50%"><img src="docs/screenshots/gameplay-top-down.png" alt="Top-down view: a lie is caught and the in-game guide explains it"/></td>
</tr>
<tr>
<td align="center">Section preview: the true layout is shown briefly</td>
<td align="center">Top-down view: a false memory is caught and explained</td>
</tr>
<tr>
<td width="50%"><img src="docs/screenshots/relic-choice.png" alt="Choosing one of three relics after clearing a floor"/></td>
<td width="50%"><img src="docs/screenshots/run-summary.png" alt="Run summary with a per-floor score breakdown"/></td>
</tr>
<tr>
<td align="center">Relic choice after a cleared floor</td>
<td align="center">Run summary with a per-floor breakdown</td>
</tr>
</table>

All screenshots come from a single run on seed `0x154DE301AFCAC4E5`.

---

## How the game works

### Turn structure

Each turn the player issues one command. The server then verifies the tiles around the parasite, catches any lies, drains the host's life, lets every alerted enemy act, and checks whether the floor is cleared or the run is lost.

### Hosts

| Host | Life | Drain | Map Knowledge | Cooldown | Ability |
| :--- | :---: | :---: | :---: | :---: | :--- |
| Guard | 60 | 1 / turn | 70% | 5 turns | **Brace**: halves incoming damage for 2 turns |
| Medic | 40 | 2 / turn | 75% | 6 turns | **Mend**: restores 5 HP to the host |
| Bat | 36 | 1 / 2 moves | 80% | 5 turns | **Echo**: reveals true terrain in radius 5 |
| Miner | 52 | 1 / turn | 81% | 3 turns | **Seismic Slam**: 3×3 AoE drill shockwave (10 damage) |
| Diver | 56 | 1 / turn | 90% | 3 turns | **Waterwalk & Hydro Blast**: immune to deep water; range-3 blast + knockback |
| Scout | 30 | 1 / 3 moves | 90% | 7 turns | **Flare**: reveals a large area of the map (radius 8) |
| Ghost | 32 | 1 / turn | 85% | 4 turns | **Phase**: 3 charges to pass through walls, bypass hazards, or evade attacks |

Tough hosts remember badly and fragile hosts remember well, so every possession trades survival against information.

### Enemies & Boss

Regular enemies attack from up to **3 tiles** away and trigger their special ability every **3 turns**. **The Warden** attacks from up to **7 tiles** away.

| Enemy | Life | Ability (Every 3 Turns) |
| :--- | :---: | :--- |
| Crawler | 20 | **Swarm Bite**: fast corridor patrol and melee strike |
| Sentry | 28 | **Laser Sweep**: rotating watcher with ranged beam |
| Bomber | 16 | **Volatile Blast**: 3×3 explosion on contact or death |
| Leech | 24 | **Life Siphon**: drains HP from the player and heals itself |
| Spitter | 26 | **Acid Spit**: coats neighboring tiles with damaging acid |
| Hunter | 36 | **Savage Lunge**: enrages below half HP and pursues |
| Tank | 60 | **Heavy Cannon**: fires a high-damage cannon shot |
| The Warden (Boss) | 120 | **Warden's Decree**: Floor 5 boss; 7-tile range, summons adds, enters frenzy |

### Game Modes & Floors

- **Campaign Mode (Main Game)**: A 5-floor procedural run through a fixed sequence of themes — Floor 1 **Hospital**, Floor 2 **Factory**, Floor 3 **Forest** (with water hazards), Floor 4 **Monster Lair** (`monster_home`), and Floor 5 **Boss Floor** (`boss_floor`).
- **Custom Seed Run**: Enter or randomise a 64-bit seed and choose any floor theme (`monster_home`, `hospital`, `factory`, `forest`, `boss_floor`, `ruins`) for custom replayable runs.
- **Quick Play**: Practice mode set in **Ruins** (`ruins`) with an opening guide.
- **Info Compendium & Themes**: Browse all entities and stats from the Main Menu **Info** screen, switch/lock menu backgrounds, and choose button themes in **Settings**.

### Lies and Trust

- Tiles next to the parasite are verified each turn. Hazards are verified only by stepping on them.
- A memory that turns out to be false is a **caught lie**: Trust falls by 10 and the floor score by 15.
- Possessing a host for the first time restores 20 Trust.
- At zero Trust, the next caught lie makes the host throw the parasite out.
- After two caught lies on the same host, the player may eject voluntarily.

### Floors

Each floor is procedurally generated (from 42 × 28 up to 58 × 40 tiles) and divided into four sections with moderate hazards (`Spikes`, `Poison Gas Vents`, `Deep Water`). In Campaign mode, floors progress from Floor 1 (`Hospital`) through Floor 5 (`Boss Floor` guarded by **The Warden**).

### Relics

| Relic | Effect |
| :--- | :--- |
| Iron Plating | One less damage from every hit |
| Sensory Web | Tiles are verified one step further away |
| Lie Detector Optic | Caught lies cost half as much Trust |
| Phantom Stride | Enemies notice the player one tile later |
| Viral Symbiosis | Less life drain and less strain when changing hosts |
| Chrono Anchor | One extra recall on every floor |

### Scoring

```
floor score = 500 + 2 × host life left + 3 × turns under par − 15 × lies caught
```

Par is the shortest path to the exit multiplied by 1.4 and rounded up. A floor score never falls below zero, and the run score is the sum of all cleared floors.

---

## Getting started

### Requirements

- Java 21 or later
- Apache Maven 3.9 or later
- An internet connection for the first build (Maven downloads the dependencies)

### Setup

1. Clone the repository.

   ```bash
   git clone https://github.com/ErenYeagerJinko/Viscera.git
   cd Viscera
   ```

2. Download the [art pack](https://drive.google.com/file/d/1t99QvQA2KHmSFF6YM-iQZRezZAVpQ1IG/view?usp=sharing) and extract it into `src/main/resources/`. The artwork is distributed separately and is not stored in Git; see [`ASSETS.md`](ASSETS.md). For the separately shared `audio.zip`, follow [audio setup](AUDIO.md#setup) to install the original music and effects; no conversion tools are needed.

3. Start the game.

   ```bash
   mvn javafx:run
   ```

   This starts the embedded game server and then opens the game window.

### Other commands

| Command | Purpose |
| :--- | :--- |
| `mvn test` | Run the full test suite |
| `mvn clean compile` | Compile the project |
| `mvn clean package` | Build the application |

---

## Controls

| Action | Keyboard | Mouse |
| :--- | :--- | :--- |
| Move, or possess a host | `W` `A` `S` `D` or arrow keys | On-screen pad, or click an adjacent tile |
| Wait one turn | `Space` | **Skip turn** |
| Attack | `F` | Click an enemy in reach |
| Use ability | `E` | **Ability** |
| Eject from the host | `Q` | **Eject** |
| Recall the true map | `R` | **Recall** |
| Pause | `Esc` | **Pause** |

Every key can be rebound in **Settings**.

---

## Architecture

The application follows a four-layer architecture. Each layer depends only on the layer beneath it, always through interfaces.

```mermaid
flowchart TB
    subgraph Presentation
        Client["JavaFX client<br/>screens, renderers, HUD, input, sound"]
        Api["REST API (Javalin)<br/>controllers, DTOs, visibility filter"]
    end
    subgraph Business
        Services["Services<br/>runs, profiles, leaderboard, saves, admin"]
        Engine["Game engine<br/>generation, beliefs, turns, AI"]
    end
    subgraph Persistence
        Orm["Hibernate ORM"]
        Dal["JDBC data access"]
    end
    Db[("SQLite (WAL)")]

    Client -- "HTTP / JSON" --> Api
    Api --> Services
    Services --> Engine
    Services --> Orm
    Services --> Dal
    Orm --> Db
    Dal --> Db
```

**Key design decisions**

- **Authoritative local server.** The client talks to an embedded REST server over HTTP and receives only the current host's beliefs. The true map is sent only inside a flagged preview or recall, every unverified tile is marked the same way, and believed hazards are sent as plain floor. This prevents the client from revealing which memories are false.
- **Pure game engine.** The engine contains no HTTP, JSON or SQL and is deterministic for a given seed, which keeps it fully unit-testable.
- **Dual persistence.** Hibernate handles profiles, settings and content definitions. Plain JDBC stores a finished run atomically across `game_run`, `floor_stat`, `possession` and `run_relic` in a single transaction. Both share one HikariCP connection pool.
- **Safe save files.** Saved runs are deserialized through an `ObjectInputFilter` allow-list.

### Design patterns

| Pattern | Use |
| :--- | :--- |
| Strategy | Host abilities and enemy behaviour |
| State | Game flow: preview, player turn, enemy turn, hostless, floor complete, game over |
| Command | Player inputs as command objects, enabling replays |
| Observer | Game event bus for lies, possessions, damage and deaths |
| Factory Method | Creation of hosts, enemies and hazards |
| Decorator | Relic effects on stats and scores |
| Builder | Floor assembly and run configuration |
| Template Method | The enemy turn: detect, decide, act |
| DAO / Repository | Isolation of SQL and ORM code |

---

## Technology

| Area | Technology |
| :--- | :--- |
| Language | Java 21 |
| User interface | JavaFX 21 (Canvas rendering) |
| REST server | Javalin 6, Jackson |
| HTTP client | `java.net.http.HttpClient` |
| Persistence | Hibernate 6, JDBC, HikariCP, SQLite |
| Testing | JUnit 5, Mockito |
| Build | Maven |

---

## Project structure

```
Viscera/
├── pom.xml
├── README.md
├── ASSETS.md                 Art pack setup and asset notes
├── docs/screenshots/         Images used in this README
└── src/
    ├── main/java/com/viscera/
    │   ├── api/              REST server, controllers, DTOs, visibility filter
    │   ├── client/           JavaFX application: screens, renderers, HUD, input, sound
    │   ├── engine/           Game engine: beliefs, generation, model, patterns, turns
    │   ├── service/          Business services
    │   ├── orm/              Hibernate entities and repositories
    │   ├── dal/              JDBC access, connection pool, migrations
    │   ├── snapshot/         Save files and deserialization filter
    │   └── exception/        Typed exceptions mapped to HTTP status codes
    ├── main/resources/       Art pack location (not stored in Git)
    └── test/java/com/viscera/  Tests for every layer
```

---

## Testing

The suite contains **714 tests** across all layers:

- **Engine:** floor generation, belief maps, lie detection, Trust, possession and turn resolution
- **Services:** runs, saves, profiles and the leaderboard
- **REST API:** status codes, validation and the anti-cheat visibility rule
- **Client:** input mapping, rendering calculations, screen logic and the in-game guide

```bash
mvn test
```

---

## Team

Developed by **Team Yeagerists++** for the Software Construction & Design course at **FAST-NUCES, Lahore**, under the supervision of **Arsalan Asif**.

| Member | Roll number | Responsibility |
| :--- | :---: | :--- |
| Abdul Ahad Shams | 24L-3029 | Game engine, procedural generation, turn simulation, AI, design patterns, artwork |
| M. Anas | 24L-3004 | Services, persistence (JDBC and Hibernate), security, save files, build |
| M. Babar Shahzad | 24L-3047 | REST API, networking, JavaFX client, renderers, user experience and accessibility |
