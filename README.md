# Viscera: Hollow Hosts - FAST NUCES

## Project Overview
**Viscera: Hollow Hosts** is a JavaFX-based turn-based stealth roguelike developed for **Software Construction & Design**.  
You play as a parasite that survives by possessing hosts (`Guard`, `Medic`, `Bat`, `Miner`, `Diver`, `Scout`, `Ghost`). Each host carries its own partial and unreliable memory of the floor—corridors, walls, hazards, and exits may be lies. You navigate by your host's belief map, expose lies to manage Trust, and reach the exit before your host collapses.  
The application runs a JavaFX desktop client backed by an embedded local Javalin REST server and SQLite persistence, keeping true map state authoritative on the server.

## Demo Video
> **Demo Video:** [Watch Demo Video](ADD_DEMO_VIDEO_LINK_HERE)

## University Details
| | |
|---|---|
| **University** | FAST National University of Computer and Emerging Sciences |
| **Campus** | Lahore |
| **Course** | Software Construction and Development |
| **Instructor** | Arsalan Asif |
| **Team** | Team Yeagerists++ |

## Contributors
- **Abdul Ahad Shams**  
  - **Roll Number:** 24L-3029  
  - **GitHub:** [ErenYeagerJinko](https://github.com/ErenYeagerJinko)  
  - **Focus:** Game engine, procedural generation, turn simulation, AI, design patterns, artwork & sprites

- **M. Anas**  
  - **Roll Number:** 24L-3004  
  - **GitHub:** [Plagiaryze2](https://github.com/Plagiaryze2)  
  - **Focus:** Services, persistence (JDBC & Hibernate), security, save files, audio, build

- **M. Babar Shahzad**  
  - **Roll Number:** 24L-3047  
  - **GitHub:** [babarshahzad2005](https://github.com/babarshahzad2005)  
  - **Focus:** REST API, networking, JavaFX client, renderers, user experience & accessibility

## Tech Stack
- **Language:** Java 21
- **Framework:** JavaFX 21 (Canvas rendering), JUnit 5, Mockito
- **Server & Networking:** Javalin 6, Jackson, `java.net.http.HttpClient`
- **Persistence:** Hibernate 6, JDBC, HikariCP, SQLite
- **Build Tool:** Apache Maven
- **Version Control:** Git & GitHub

## Features
- **Core Gameplay**
  - Unreliable host belief maps with lie detection and Trust management
  - Possession, host abilities, voluntary eject (after 2 caught lies), and 5-turn hostless survival
  - Section previews and 2 recalls per floor to inspect the true layout
  - Telegraphed enemy intents, 7 enemy types, and Floor 5 boss (**The Warden**)
  - 6 selectable relics between floors

- **Game Modes & Floors**
  - 5-floor **Campaign Mode** (`hospital`, `factory`, `forest`, `monster_home`, `boss_floor`)
  - **Custom Seed Runs** with deterministic 64-bit seeds and selectable themes
  - **Quick Play** practice floor (`ruins`) and **Info** compendium

- **Views & Audio**
  - Top-down view and 2.5D isometric view (selectable in Settings) with themed tiles and directional turn corners
  - Context-aware background music and event-driven sound effects with live volume and soundtrack controls

- **Persistence & Accessibility**
  - Profiles, settings, **Save** checkpoints (resume in-place without quitting), **Save and quit**, run history, and local leaderboard
  - High-contrast mode, reduced motion, rebindable keys, and mouse/keyboard controls

## Screenshots
![Main Menu](docs/screenshots/main_menu.webp)
**Main Menu**

![Gameplay](docs/screenshots/game_screen.webp)
**Gameplay**

![Recall Screen](docs/screenshots/recall_screen.webp)
**Recall Screen**

![Settings](docs/screenshots/settings.webp)
**Settings**

![Game Over](docs/screenshots/game_over.webp)
**Game Over**

## How to Run

### Prerequisites
Make sure you have **Java Development Kit (JDK 21+)** and **Apache Maven (3.9+)** installed and configured in your system `PATH`.

Verify your installation:

```bash
java --version
mvn --version
```

### Steps to Run

1. **Clone the repository:**

   ```bash
   git clone https://github.com/ErenYeagerJinko/Viscera.git
   cd Viscera
   ```

2. **Install assets and audio:**

   Download [`resources.zip`](https://drive.google.com/file/d/1clUHqTp-IoZYPeoB8438eqQv3h5Bvbp2/view?usp=sharing) and extract its contents into `src/main/resources/`. This archive contains all required sprites, tiles, UI themes, backgrounds, and audio files.

3. **Build and Run:**

   ```bash
   mvn javafx:run
   ```

   To run the test suite:

   ```bash
   mvn test
   ```

© Developed by Team Yeagerists++ as an academic project for the Software Construction and Development course at FAST-NUCES, Lahore. All rights reserved. All rights
