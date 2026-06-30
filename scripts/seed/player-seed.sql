-- Deterministic seed data for player-service database
-- Safe for repeated runs (inserts only when rows do not already exist)

INSERT INTO player (id, username, email, password, role, active)
SELECT 900001, 'seed_owner_alpha', 'seed_owner_alpha@seed.local', 'seed-pass-1', 'PLAYER', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM player
    WHERE id = 900001 OR username = 'seed_owner_alpha' OR email = 'seed_owner_alpha@seed.local'
);

INSERT INTO player (id, username, email, password, role, active)
SELECT 900002, 'seed_member_alpha', 'seed_member_alpha@seed.local', 'seed-pass-2', 'PLAYER', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM player
    WHERE id = 900002 OR username = 'seed_member_alpha' OR email = 'seed_member_alpha@seed.local'
);

INSERT INTO player (id, username, email, password, role, active)
SELECT 900003, 'seed_owner_beta', 'seed_owner_beta@seed.local', 'seed-pass-3', 'PLAYER', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM player
    WHERE id = 900003 OR username = 'seed_owner_beta' OR email = 'seed_owner_beta@seed.local'
);

INSERT INTO player (id, username, email, password, role, active)
SELECT 900004, 'seed_member_beta', 'seed_member_beta@seed.local', 'seed-pass-4', 'PLAYER', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM player
    WHERE id = 900004 OR username = 'seed_member_beta' OR email = 'seed_member_beta@seed.local'
);

INSERT INTO team (id, name, owner_id)
SELECT 910001, 'Seed Alpha Squad', 900001
WHERE EXISTS (SELECT 1 FROM player WHERE id = 900001)
  AND NOT EXISTS (SELECT 1 FROM team WHERE id = 910001 OR name = 'Seed Alpha Squad');

INSERT INTO team (id, name, owner_id)
SELECT 910002, 'Seed Beta Squad', 900003
WHERE EXISTS (SELECT 1 FROM player WHERE id = 900003)
  AND NOT EXISTS (SELECT 1 FROM team WHERE id = 910002 OR name = 'Seed Beta Squad');

INSERT INTO team_member (id, team_id, player_id)
SELECT 920001, 910001, 900001
WHERE EXISTS (SELECT 1 FROM team WHERE id = 910001)
  AND EXISTS (SELECT 1 FROM player WHERE id = 900001)
  AND NOT EXISTS (SELECT 1 FROM team_member WHERE id = 920001 OR player_id = 900001);

INSERT INTO team_member (id, team_id, player_id)
SELECT 920002, 910001, 900002
WHERE EXISTS (SELECT 1 FROM team WHERE id = 910001)
  AND EXISTS (SELECT 1 FROM player WHERE id = 900002)
  AND NOT EXISTS (SELECT 1 FROM team_member WHERE id = 920002 OR player_id = 900002);

INSERT INTO team_member (id, team_id, player_id)
SELECT 920003, 910002, 900003
WHERE EXISTS (SELECT 1 FROM team WHERE id = 910002)
  AND EXISTS (SELECT 1 FROM player WHERE id = 900003)
  AND NOT EXISTS (SELECT 1 FROM team_member WHERE id = 920003 OR player_id = 900003);

INSERT INTO team_member (id, team_id, player_id)
SELECT 920004, 910002, 900004
WHERE EXISTS (SELECT 1 FROM team WHERE id = 910002)
  AND EXISTS (SELECT 1 FROM player WHERE id = 900004)
  AND NOT EXISTS (SELECT 1 FROM team_member WHERE id = 920004 OR player_id = 900004);

INSERT INTO player_stats (id, player_id, matches_played, wins, losses, total_kills, total_deaths, rank_points)
SELECT 930001, 900001, 12, 8, 4, 120, 70, 1180
WHERE EXISTS (SELECT 1 FROM player WHERE id = 900001)
  AND NOT EXISTS (SELECT 1 FROM player_stats WHERE id = 930001 OR player_id = 900001);

INSERT INTO player_stats (id, player_id, matches_played, wins, losses, total_kills, total_deaths, rank_points)
SELECT 930002, 900002, 10, 5, 5, 88, 80, 1028
WHERE EXISTS (SELECT 1 FROM player WHERE id = 900002)
  AND NOT EXISTS (SELECT 1 FROM player_stats WHERE id = 930002 OR player_id = 900002);

INSERT INTO player_stats (id, player_id, matches_played, wins, losses, total_kills, total_deaths, rank_points)
SELECT 930003, 900003, 14, 9, 5, 140, 76, 1214
WHERE EXISTS (SELECT 1 FROM player WHERE id = 900003)
  AND NOT EXISTS (SELECT 1 FROM player_stats WHERE id = 930003 OR player_id = 900003);

INSERT INTO player_stats (id, player_id, matches_played, wins, losses, total_kills, total_deaths, rank_points)
SELECT 930004, 900004, 9, 4, 5, 71, 74, 997
WHERE EXISTS (SELECT 1 FROM player WHERE id = 900004)
  AND NOT EXISTS (SELECT 1 FROM player_stats WHERE id = 930004 OR player_id = 900004);
