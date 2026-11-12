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

The game is engineered around a four-layer architecture (**UI**, **Business**, **ORM**, and **DAL**) adhering to the Dependency Inversion Principle:

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                             PRESENTATION LAYER (UI)                         │
│  JavaFX Client (2.5D Isometric Canvas, 2D Sprites, Screens, HUD, InputMapper)│
│  Javalin REST API Controllers (JSON Endpoints, Request Validation, DTOs)    │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │ Calls via Service Interfaces
┌──────────────────────────────────────▼──────────────────────────────────────┐
│                              BUSINESS LAYER                                 │
│  Services (RunService, ProfileService, LeaderboardService, SnapshotService) │
│  Game Engine (FloorGenerator, BeliefBuilder, TurnEngine, ScoreCalculator)   │
│  Domain Entities (Parasite, Host, Enemy, Hazard, Relic, Floor, Section)    │
│  Design Patterns (Strategy, State, Command, Observer, Factory, Decorator)   │
└───────────────────┬─────────────────────────────────────┬───────────────────┘
                    │ Calls Repositories                  │ Calls DAOs
┌───────────────────▼─────────────────┐   ┌───────────────▼───────────────────┐
│              ORM LAYER              │   │             DAL LAYER             │
│  Hibernate 6 (JPA) Repositories     │   │  Plain JDBC DAOs (Transactions,   │
│  Entity Mappings & Relationships    │   │  Batch Inserts, Aggregations)     │
└───────────────────┬─────────────────┘   └───────────────┬───────────────────┘
                    │                                     │
                    └──────────────────┬──────────────────┘
                                       │ HikariCP Connection Pool
                                       ▼
                         ┌───────────────────────────┐
                         │   SQLite Embedded Store   │
                         │  (WAL Mode, Foreign Keys) │
                         └───────────────────────────┘
```

### Key Technical Highlights:
- **Authoritative Local Server:** The game runs offline. The client communicates with the internal Javalin server over an HTTP/JSON REST API (`java.net.http.HttpClient`). The server only sends believed tiles during normal gameplay, preventing client-side memory inspection cheats.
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
└── src/
    └── main/
        └── java/
            └── com/viscera/
                ├── api/                       # REST Server, Javalin Controllers & DTOs
                │   ├── controller/
                │   ├── dto/
                │   └── server/
                ├── client/                    # JavaFX Application, 2.5D/2D Canvas, HUD & Screens
                │   ├── api/
                │   └── ui/
                │       ├── component/
                │       ├── input/
                │       ├── render/
                │       ├── screen/
                │       └── state/
                ├── dal/                       # Plain JDBC Data Access Layer, HikariCP & Migrations
                │   ├── connection/
                │   ├── dao/
                │   └── migration/
                ├── engine/                    # Pure Game Simulation Engine & Design Patterns
                │   ├── belief/
                │   ├── generation/
                │   ├── model/
                │   ├── pattern/
                │   │   ├── builder/
                │   │   ├── command/
                │   │   ├── decorator/
                │   │   ├── factory/
                │   │   ├── observer/
                │   │   ├── state/
                │   │   ├── strategy/
                │   │   └── template/
                │   ├── scoring/
                │   └── turn/
                ├── exception/                 # Strongly typed custom exceptions
                ├── orm/                       # Hibernate 6 Entities & JPA Repositories
                │   ├── config/
                │   ├── entity/
                │   └── repository/
                ├── service/                   # Core Business Services interfaces & implementations
                └── snapshot/                  # Binary save/resume snapshots & ObjectInputFilter
```

---

## 🛠️ Build & Testing Requirements

- **Java Version:** OpenJDK 21 (LTS) or higher
- **Build Tool:** Apache Maven 3.9+
- **Quality Gates:**
  - **JaCoCo Coverage:** $\ge 80\%$ line coverage and $\ge 70\%$ branch coverage for `com.viscera.engine.*`, `com.viscera.service.*`, and `com.viscera.snapshot.*`.
  - **Doclint:** Clean JavaDoc on all public classes, methods, and constructors with doclint enabled (`doclint=all`).

### Common Commands:
```bash
# Compile the project
mvn clean compile

# Run JUnit 5 test suite
mvn test

# Run tests, build JaCoCo coverage reports, and verify quality gates
mvn verify

# Generate JavaDoc documentation
mvn javadoc:javadoc
```

---