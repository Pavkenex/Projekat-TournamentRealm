-- Deterministic seed data for reward-service database
-- Player IDs and tournament IDs align with player/tournament seed files

INSERT INTO wallet (id, player_id, balance)
SELECT 950001, 900001, 1000.00
WHERE NOT EXISTS (SELECT 1 FROM wallet WHERE id = 950001 OR player_id = 900001);

INSERT INTO wallet (id, player_id, balance)
SELECT 950002, 900003, 0.00
WHERE NOT EXISTS (SELECT 1 FROM wallet WHERE id = 950002 OR player_id = 900003);

INSERT INTO reward (id, tournament_id, total_amount, distributed)
SELECT 940001, 920002, 1000.00, TRUE
WHERE NOT EXISTS (SELECT 1 FROM reward WHERE id = 940001 OR tournament_id = 920002);

INSERT INTO reward (id, tournament_id, total_amount, distributed)
SELECT 940002, 920001, 2500.00, FALSE
WHERE NOT EXISTS (SELECT 1 FROM reward WHERE id = 940002 OR tournament_id = 920001);

INSERT INTO `transaction` (id, wallet_id, amount, type, description)
SELECT 960001, 950001, 1000.00, 'CREDIT', 'Seed payout for tournament 920002'
WHERE EXISTS (SELECT 1 FROM wallet WHERE id = 950001)
  AND NOT EXISTS (SELECT 1 FROM `transaction` WHERE id = 960001);

INSERT INTO reward_distribution (id, reward_id, player_id, amount)
SELECT 970001, 940001, 900001, 1000.00
WHERE EXISTS (SELECT 1 FROM reward WHERE id = 940001)
  AND NOT EXISTS (SELECT 1 FROM reward_distribution WHERE id = 970001 OR reward_id = 940001);
