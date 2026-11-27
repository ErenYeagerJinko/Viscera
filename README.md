# Viscera: Hollow Hosts

> A single-player, turn-based stealth roguelike for the desktop featuring unreliable belief maps, deterministic level generation, and host possession mechanics.

---

## 👥 Team Information — Team Yeagerists++

**National University of Computer and Emerging Sciences (FAST-NUCES), Lahore**  
**Course Instructor:** Arsalan Asif  

| Member | Roll Number | Primary Architectural Role |
| :--- | :--- | :--- |
| **Abdul Ahad Shams** | 24L-3029 | Game Engine, Procedural Generation, Turn Simulation & Design Patterns |
| **M. Anas** | 24L-3004 | Backend Services, Dual Persistence (DAL JDBC + ORM Hibernate), Security & Serialization |
| **M. Babar Shahzad** | 24L-3047 | REST API Controllers, Networking, JavaFX Presentation & 2.5D/2D Renderers |

---

## 🎮 Game Concept & Mechanics

In traditional roguelikes, the game world is hidden under fog of war, but any revealed information is guaranteed to be strictly true. **Viscera: Hollow Hosts** subverts this paradigm:
- **Possession & Unreliable Memory:** The player controls an amorphous parasite that survives by possessing human hosts (Guard, Bat, Scout, Medic). Each host carries a distorted, partially incorrect **"belief map"** of the floor.
- **Caught Lies & Trust Meter:** Believed tiles shimmer with uncertainty. When the player steps onto or verifies adjacent tiles, any discrepancy is caught as a **"lie"**. Caught lies lower the player's Trust meter and unlock the ability to eject from the host (unlocked after 2 caught lies).
- **Life Drain & Hostless Window:** Every turn steadily drains host vitality. If the host expires or the player ejects, the parasite enters a high-stakes **5-turn hostless window** to possess another host before succumbing.
- **Section Previews & Recalls:** Each floor is partitioned into sections. The true map of the first section is revealed for 5 seconds before going dark; subsequent sections give progressively less preview time. Players can recall the true map up to twice per floor.
- **Visual Presentation:** A **2.5D Isometric tile grid** paired with **2D billboard entity sprites**, dynamic visual shimmer effects for unverified belief tiles, and visible telegraphs for enemy attacks.
- **Deterministic 64-Bit Replays:** Every floor is generated deterministically from a 64-bit seed. Combining the initial seed with recorded player commands allows runs to be verified and replayed turn-by-turn.
- **Floors & Progression:** 5 procedurally generated floors of escalating dimensions ($36 \times 24$ up to $52 \times 36$) and threat/hazard budgets, culminating in a 6th boss floor guarded by **The Warden**.

---

## 🏛️ System Architecture

The system is engineered around an authoritative four-layer architecture (**UI**, **Business**, **ORM**, and **DAL**) strictly adhering to the **Dependency Inversion Principle**. Each layer communicates solely with the layer below it through explicit interfaces and Data Transfer Objects (DTOs):

| Tier | Layer | Tech Stack | Components & Responsibilities |
| :---: | :--- | :--- | :--- |
| **I** | **Presentation Layer** | `JavaFX 21`<br>`Javalin 6`<br>`HttpClient` | • **JavaFX Client:** 2.5D isometric map canvas, 2D billboard entity sprites, HUD gauges (HP, Trust, Recalls), and input mapper (WASD/arrows/touch D-pad).<br>• **Javalin REST API:** Authoritative local HTTP/JSON endpoints, request validation, and command DTO mapping. |
| ⬇️ | *Protocol Boundary* | *HTTP / JSON* | *Sends JSON command payloads; returns authoritative belief views (true maps hidden outside preview).* |
| **II** | **Business Layer** | `Java 21 Core`<br>`JUnit 5` | • **Pure Game Engine:** Deterministic 64-bit procedural generation (`FloorGenerator`), imperfect memory maps (`BeliefBuilder`), caught-lie verification (`LieDetector`), and turn life drain (`TurnEngine`).<br>• **Services:** `RunService`, `ProfileService`, `LeaderboardService`, `SnapshotService`, `AdminService`.<br>• **9 Design Patterns:** Strategy, State, Command, Observer, Factory, Decorator, Builder, Template Method, DAO. |
| ⬇️ | *Contract Boundary* | *Interfaces* | *Decoupled contracts (`ProfileDao`, `RunDao`, `PlayerRepository`) implementing Dependency Inversion.* |
| **III** | **Dual Persistence** | `Hibernate 6`<br>`Plain JDBC`<br>`HikariCP` | • **Hibernate ORM:** Object-relational mapping, player profiles, game run entities, and cascading operations.<br>• **Plain JDBC (DAL):** Atomic multi-table batch inserts on run completion (`game_run`, `floor_stat`, `possession`, `run_relic`) inside explicit transactions with rollback on failure, plus aggregate leaderboard queries. |
| ⬇️ | *Resource Boundary* | *HikariCP Pool* | *Shared connection pool bridging Hibernate sessions (`session.doWork`) and raw JDBC connections.* |
| **IV** | **Storage Engine** | `SQLite 3` | • **Embedded Database:** Zero-config local `viscera.db` running in Write-Ahead Logging (`WAL`) mode with foreign key checks strictly enforced.<br>• **Migrations:** Startup runner applying numbered SQL DDL scripts (`DatabaseMigrator`). |

### Architectural Highlights:
- **Authoritative Local Server:** The game client communicates with an internal embedded Javalin REST API over `java.net.http.HttpClient`. The server sends only believed tiles during gameplay, preventing client-side memory-inspection cheating.
- **Dual Persistence Strategy:** 
  - **Plain JDBC (DAL):** Used for atomic multi-table batch inserts on run completion (`game_run`, `floor_stat`, `possession`, `run_relic`) inside explicit transactions with rollback on failure, as well as complex aggregate queries for the leaderboard.
  - **Hibernate 6 (ORM):** Used for object-graph mapping, player profiles, cascading deletes, and content definitions.
  - Both share a single **HikariCP** connection pool connected to an embedded SQLite database (`viscera.db`) running in Write-Ahead Logging (WAL) mode.
- **Serialization Security:** Game saves and settings snapshots implement `Serializable` and are safeguarded by a custom `java.io.ObjectInputFilter` (`SnapshotFilter`) whitelist to eliminate arbitrary deserialization exploits.

---

## 🧩 Design Patterns Implemented

| Pattern | Category | Planned Application in Viscera |
| :--- | :--- | :--- |
| **Strategy** | Behavioural | Interchangeable host abilities (`Brace`, `Echo`, `Flare`, `Mend`) and enemy AI movement routines. |
| **State** | Behavioural | Game flow machine: `PreviewState`, `PlayerTurnState`, `EnemyTurnState`, `HostlessState`, `FloorCompleteState`, `GameOverState`. |
| **Command** | Behavioural | Player inputs encapsulated as `MoveCommand`, `SkipCommand`, `EjectCommand`, `UseAbilityCommand`, `RecallCommand` for deterministic replays. |
| **Observer** | Behavioural | Server-side `GameEventBus` publishing events (`LieCaught`, `Possessed`, `DamageTaken`, `HostDied`) to HUD, logs, and statistics collectors. |
| **Factory Method** | Creational | `HostFactory`, `EnemyFactory`, and `HazardFactory` instantiating entities based on content definitions stored in the database. |
| **Decorator** | Structural | `ScoreCalculatorDecorator` and `RelicStatDecorator` dynamically modifying scores and attributes without modifying base classes. |
| **Builder** | Creational | `FloorBuilder` assembling dungeon components step-by-step within budgets; `RunConfig.Builder` creating customized runs. |
| **Template Method** | Behavioural | `AbstractEnemy` defining the invariant turn skeleton (`detect` $\rightarrow$ `decide` $\rightarrow$ `act`) with subclass hooks. |
| **DAO / Repository**| Architectural | DAO interfaces (`ProfileDao`, `RunDao`, `SaveGameDao`, `ContentDao`) isolating SQL queries and ORM code from upper layers. |

---

## 📁 Project Directory Structure

```
Viscera/
├── pom.xml                                    # Maven multi-dependency build file
├── plan.md                                    # Detailed task & attribute/method allocation plan
├── README.md                                  # Project overview and setup guide
├── Viscera_Hollow_Hosts_Proposal.pdf          # Full formal project proposal specification
├── gdd.pdf                                    # Game Design Document & Delivery Plan v1.0
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/viscera/
    │   │       ├── api/                       # REST Server, Javalin Controllers & DTOs
    │   │       ├── client/                    # JavaFX Application, 2.5D Isometric Canvas, 2D Sprites, HUD & Screens
    │   │       ├── dal/                       # Plain JDBC Data Access Layer, HikariCP & Migrations
    │   │       ├── engine/                    # Pure Game Simulation Engine & Design Patterns
    │   │       │   ├── belief/
    │   │       │   ├── generation/
    │   │       │   ├── model/
    │   │       │   ├── pattern/
    │   │       │   │   ├── builder/
    │   │       │   │   ├── command/
    │   │       │   │   ├── decorator/
    │   │       │   │   ├── factory/
    │   │       │   │   ├── observer/
    │   │       │   │   ├── state/
    │   │       │   │   ├── strategy/
    │   │       │   │   └── template/
    │   │       │   ├── scoring/
    │   │       │   └── turn/
    │   │       ├── exception/                 # Strongly typed custom exceptions
    │   │       ├── orm/                       # Hibernate 6 Entities & JPA Repositories
    │   │       ├── service/                   # Core Business Services interfaces & implementations
    │   │       └── snapshot/                  # Binary save/resume snapshots & ObjectInputFilter
    │   └── resources/                         # Standard asset directory (Drive assets extracted here, gitignored)
    └── test/
        └── java/
            └── com/viscera/                   # JUnit 5 & Mockito tests (Business Layer only)
                ├── engine/                    # Core Game Engine & Simulation tests
                └── service/                   # Business Services tests (Mockito for mock data)
```

---

## 📦 Game Resources & Assets (Google Drive)

All visual and audio assets (sprites, isometric tilesets, textures, audio) are hosted externally and are **never committed to Git**:

* 📥 **Resource Download:** [Download Assets from Google Drive](https://drive.google.com/file/d/1U09mkOLSNE4HzfgZOAB-xaffeJI0qS_C/view?usp=sharing)
* **Setup Instructions:** Extract the contents of the downloaded ZIP directly into [`src/main/resources/`](src/main/resources/) at the project root. This directory is tracked via `.gitkeep`, while its asset contents are ignored in `.gitignore`.

---

## 🎨 Visual Presentation Model

* **Map:** **Top-down** by default (32×32 tiles), with a **2.5D isometric** view selectable in Settings ($x_s = (x - y) \cdot \frac{tileW}{2}$, $y_s = (x + y) \cdot \frac{tileH}{4}$, diamond tiles with extruded walls).
* **Entities:** Rendered as **2D sprites** anchored to the center of each tile, with next-step telegraphs for enemies.
* **Belief Layer:** Unverified believed tiles shimmer dynamically with alpha oscillations; verified tiles are drawn solid.

---

## 🛠️ Build & Testing Requirements

- **Java Version:** OpenJDK 21 (LTS) or higher
- **Build Tool:** Apache Maven 3.9+
- **Testing Framework:** **JUnit 5** with **Mockito** for mock data and dependency isolation.
- **Testing Scope:** The **Business Layer** (`com.viscera.engine.*`, `com.viscera.service.*`) is tested for deterministic generation, belief map lie detection and turn mechanics without live databases; the **REST layer** (`com.viscera.api.*`) for status codes and the visibility rule; and the **client** (`com.viscera.client.*`) for input mapping, rendering maths and screen logic.

### Common Commands:
```bash
# Compile the project
mvn clean compile

# Run JUnit 5 test suite with Mockito
mvn test

# Package the application
mvn clean package

# Run the game (starts the local game server, then opens the window)
mvn javafx:run
```

---

## 🏷️ Technologies

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#)
[![JavaFX](https://img.shields.io/badge/JavaFX-21-FF8800?style=for-the-badge&logo=java&logoColor=white)](#)
[![Javalin](https://img.shields.io/badge/Javalin-REST-007ACC?style=for-the-badge&logo=fastapi&logoColor=white)](#)
[![SQLite](https://img.shields.io/badge/SQLite-3-003B57?style=for-the-badge&logo=sqlite&logoColor=white)](#)
[![Hibernate 6](https://img.shields.io/badge/Hibernate-6-59666C?style=for-the-badge&logo=hibernate&logoColor=white)](#)
[![HikariCP](https://img.shields.io/badge/HikariCP-Connection_Pool-2B5797?style=for-the-badge)](#)
[![Roguelike](https://img.shields.io/badge/Genre-Roguelike-DA291C?style=for-the-badge&logo=game-and-watch&logoColor=white)](#)
[![Turn-Based](https://img.shields.io/badge/Style-Turn--Based-6F42C1?style=for-the-badge)](#)
[![Stealth](https://img.shields.io/badge/Mechanic-Stealth-24292E?style=for-the-badge)](#)
[![Procedural Generation](https://img.shields.io/badge/World-Procedural_Gen-2EA44F?style=for-the-badge)](#)
[![Design Patterns](https://img.shields.io/badge/OOP-Design_Patterns-E36209?style=for-the-badge)](#)
[![Clean Architecture](https://img.shields.io/badge/Pattern-Clean_Architecture-0366D6?style=for-the-badge)](#)

---