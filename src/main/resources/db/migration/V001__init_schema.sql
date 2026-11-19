-- ============================================================================
-- V001: Initial Database Schema for Viscera: Hollow Hosts
-- Compliant with GDD §8.6 and plan.md §2.1.1 (10 SQLite Tables with Foreign Keys)
-- ============================================================================

-- 1. Schema Version Tracking Table
CREATE TABLE IF NOT EXISTS schema_version (
    version INTEGER PRIMARY KEY,
    description TEXT NOT NULL,
    applied_at TEXT NOT NULL
);

-- 2. Player Profiles
CREATE TABLE IF NOT EXISTS player (
    player_id TEXT PRIMARY KEY,
    username TEXT NOT NULL UNIQUE,
    created_at TEXT NOT NULL
);

-- 3. Player Settings & Preferences
CREATE TABLE IF NOT EXISTS setting (
    player_id TEXT PRIMARY KEY,
    volume INTEGER NOT NULL DEFAULT 80,
    key_bindings_json TEXT NOT NULL DEFAULT '{}',
    colorblind_mode INTEGER NOT NULL DEFAULT 0,
    reduced_motion INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (player_id) REFERENCES player(player_id) ON DELETE CASCADE
);

-- 4. Completed / Active Game Runs
CREATE TABLE IF NOT EXISTS game_run (
    run_id TEXT PRIMARY KEY,
    player_id TEXT,
    seed INTEGER NOT NULL,
    total_score INTEGER NOT NULL DEFAULT 0,
    floors_cleared INTEGER NOT NULL DEFAULT 0,
    total_lies_caught INTEGER NOT NULL DEFAULT 0,
    is_completed INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL,
    FOREIGN KEY (player_id) REFERENCES player(player_id) ON DELETE CASCADE
);

-- 5. Per-Floor Metrics and Statistics
CREATE TABLE IF NOT EXISTS floor_stat (
    floor_stat_id TEXT PRIMARY KEY,
    run_id TEXT NOT NULL,
    floor_number INTEGER NOT NULL,
    turns_taken INTEGER NOT NULL,
    par_turns INTEGER NOT NULL,
    lies_caught INTEGER NOT NULL DEFAULT 0,
    score INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (run_id) REFERENCES game_run(run_id) ON DELETE CASCADE
);

-- 6. Host Possession History per Run
CREATE TABLE IF NOT EXISTS possession (
    possession_id TEXT PRIMARY KEY,
    run_id TEXT NOT NULL,
    host_type TEXT NOT NULL,
    turns_held INTEGER NOT NULL DEFAULT 0,
    damage_absorbed INTEGER NOT NULL DEFAULT 0,
    ejected INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (run_id) REFERENCES game_run(run_id) ON DELETE CASCADE
);

-- 7. Relics Acquired during Runs
CREATE TABLE IF NOT EXISTS run_relic (
    run_relic_id TEXT PRIMARY KEY,
    run_id TEXT NOT NULL,
    relic_type TEXT NOT NULL,
    acquired_floor INTEGER NOT NULL,
    FOREIGN KEY (run_id) REFERENCES game_run(run_id) ON DELETE CASCADE
);

-- 8. Binary Saved Game Snapshots (One active slot per player)
CREATE TABLE IF NOT EXISTS save_game (
    save_id TEXT PRIMARY KEY,
    player_id TEXT NOT NULL UNIQUE,
    snapshot_bytes BLOB NOT NULL,
    generator_version INTEGER NOT NULL,
    updated_at TEXT NOT NULL,
    FOREIGN KEY (player_id) REFERENCES player(player_id) ON DELETE CASCADE
);

-- 9. Game Content & Balance Definitions
CREATE TABLE IF NOT EXISTS content_definition (
    content_id TEXT PRIMARY KEY,
    entity_type TEXT NOT NULL,
    name TEXT NOT NULL UNIQUE,
    base_hp INTEGER NOT NULL DEFAULT 0,
    cooldown INTEGER NOT NULL DEFAULT 0,
    accuracy REAL NOT NULL DEFAULT 0.0,
    cost INTEGER NOT NULL DEFAULT 0
);

-- 10. Administrator Accounts
CREATE TABLE IF NOT EXISTS admin_account (
    admin_id TEXT PRIMARY KEY,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    salt TEXT NOT NULL,
    last_login TEXT
);

-- ============================================================================
-- Indexes for High-Performance Queries & Foreign Key Lookups
-- ============================================================================
CREATE INDEX IF NOT EXISTS idx_player_username ON player(username);
CREATE INDEX IF NOT EXISTS idx_game_run_player ON game_run(player_id);
CREATE INDEX IF NOT EXISTS idx_game_run_score ON game_run(total_score DESC);
CREATE INDEX IF NOT EXISTS idx_floor_stat_run ON floor_stat(run_id);
CREATE INDEX IF NOT EXISTS idx_possession_run ON possession(run_id);
CREATE INDEX IF NOT EXISTS idx_run_relic_run ON run_relic(run_id);
