-- Deterministic seed data for tournament-service database
-- Team IDs are aligned with player-seed.sql (910001 and 910002)

INSERT INTO tournament (id, name, game_name, start_date, status, max_teams, prize_pool)
SELECT 920001, 'Seed Open Cup', 'CS2', '2099-06-01', 'OPEN', 4, 2500.00
WHERE NOT EXISTS (SELECT 1 FROM tournament WHERE id = 920001);

INSERT INTO tournament_team (id, tournament_id, team_id, approved)
SELECT 921001, 920001, 910001, TRUE
WHERE EXISTS (SELECT 1 FROM tournament WHERE id = 920001)
  AND NOT EXISTS (SELECT 1 FROM tournament_team WHERE id = 921001 OR (tournament_id = 920001 AND team_id = 910001));

INSERT INTO tournament_team (id, tournament_id, team_id, approved)
SELECT 921002, 920001, 910002, TRUE
WHERE EXISTS (SELECT 1 FROM tournament WHERE id = 920001)
  AND NOT EXISTS (SELECT 1 FROM tournament_team WHERE id = 921002 OR (tournament_id = 920001 AND team_id = 910002));

INSERT INTO tournament (id, name, game_name, start_date, status, max_teams, prize_pool)
SELECT 920002, 'Seed Finished Cup', 'League of Legends', '2025-01-15', 'FINISHED', 2, 1000.00
WHERE NOT EXISTS (SELECT 1 FROM tournament WHERE id = 920002);

INSERT INTO tournament_team (id, tournament_id, team_id, approved)
SELECT 921003, 920002, 910001, TRUE
WHERE EXISTS (SELECT 1 FROM tournament WHERE id = 920002)
  AND NOT EXISTS (SELECT 1 FROM tournament_team WHERE id = 921003 OR (tournament_id = 920002 AND team_id = 910001));

INSERT INTO tournament_team (id, tournament_id, team_id, approved)
SELECT 921004, 920002, 910002, TRUE
WHERE EXISTS (SELECT 1 FROM tournament WHERE id = 920002)
  AND NOT EXISTS (SELECT 1 FROM tournament_team WHERE id = 921004 OR (tournament_id = 920002 AND team_id = 910002));

INSERT INTO bracket_round (id, tournament_id, round_number)
SELECT 922001, 920002, 1
WHERE EXISTS (SELECT 1 FROM tournament WHERE id = 920002)
  AND NOT EXISTS (SELECT 1 FROM bracket_round WHERE id = 922001 OR (tournament_id = 920002 AND round_number = 1));

INSERT INTO `match` (id, tournament_id, round_number, team_a_id, team_b_id, score_a, score_b, winner_team_id, status)
SELECT 923001, 920002, 1, 910001, 910002, 3, 1, 910001, 'COMPLETED'
WHERE EXISTS (SELECT 1 FROM tournament WHERE id = 920002)
  AND NOT EXISTS (SELECT 1 FROM `match` WHERE id = 923001);
