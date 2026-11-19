-- ============================================================================
-- V002: Seed Data for Hosts, Enemies, Relics & Admin Account
-- Compliant with GDD §4.1, §4.2, §4.4, §8.7 and plan.md §2.1.1
-- ============================================================================

-- 1. Seed Core Host Balance Profiles (GDD §4.1)
INSERT OR IGNORE INTO content_definition (content_id, entity_type, name, base_hp, cooldown, accuracy, cost)
VALUES 
    ('host_guard', 'HOST', 'GUARD', 30, 5, 0.70, 0),
    ('host_bat',   'HOST', 'BAT',   18, 5, 0.80, 0),
    ('host_scout', 'HOST', 'SCOUT', 15, 3, 0.90, 0),
    ('host_medic', 'HOST', 'MEDIC', 20, 6, 0.75, 0);

-- 2. Seed Core Enemy Balance Profiles (GDD §4.2)
INSERT OR IGNORE INTO content_definition (content_id, entity_type, name, base_hp, cooldown, accuracy, cost)
VALUES 
    ('enemy_crawler', 'ENEMY', 'CRAWLER', 10, 0, 0.0, 25),
    ('enemy_sentry',  'ENEMY', 'SENTRY',  14, 2, 0.0, 40),
    ('enemy_bomber',  'ENEMY', 'BOMBER',   8, 0, 0.0, 50),
    ('enemy_hunter',  'ENEMY', 'HUNTER',  18, 0, 0.0, 60);

-- 3. Seed Core Relics (GDD §4.4)
INSERT OR IGNORE INTO content_definition (content_id, entity_type, name, base_hp, cooldown, accuracy, cost)
VALUES 
    ('relic_iron_plating',        'RELIC', 'IRON_PLATING',        0, 0, 0.0, 100),
    ('relic_sensory_web',         'RELIC', 'SENSORY_WEB',         0, 0, 0.0, 100),
    ('relic_lie_detector_optic',  'RELIC', 'LIE_DETECTOR_OPTIC',  0, 0, 0.0, 100),
    ('relic_phantom_stride',      'RELIC', 'PHANTOM_STRIDE',      0, 0, 0.0, 100),
    ('relic_viral_symbiosis',     'RELIC', 'VIRAL_SYMBIOSIS',     0, 0, 0.0, 100),
    ('relic_chrono_anchor',       'RELIC', 'CHRONO_ANCHOR',       0, 0, 0.0, 100);

-- 4. Seed Bootstrap Default Administrator Account (GDD §8.7 / plan.md §2.1.1)
-- Default username: admin (password to be initialized on first run or updated via AdminService)
INSERT OR IGNORE INTO admin_account (admin_id, username, password_hash, salt, last_login)
VALUES (
    'admin_root_001',
    'admin',
    '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918', -- placeholder sha256('admin')
    'viscera_salt_2026',
    NULL
);
