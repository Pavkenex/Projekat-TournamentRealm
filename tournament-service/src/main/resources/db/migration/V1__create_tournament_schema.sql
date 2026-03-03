-- Create tournament table
CREATE TABLE tournament (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    game_name VARCHAR(50) NOT NULL,
    start_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    max_teams INT NOT NULL,
    prize_pool DECIMAL(10, 2) NOT NULL,
    CONSTRAINT chk_max_teams CHECK (max_teams >= 2 AND max_teams <= 128),
    CONSTRAINT chk_prize_pool CHECK (prize_pool > 0)
);

-- Create tournament_team table
CREATE TABLE tournament_team (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tournament_id BIGINT NOT NULL,
    team_id BIGINT NOT NULL,
    approved BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_tournament_team_tournament FOREIGN KEY (tournament_id) REFERENCES tournament(id) ON DELETE CASCADE,
    CONSTRAINT uk_tournament_team UNIQUE (tournament_id, team_id)
);

-- Create match table
CREATE TABLE `match` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tournament_id BIGINT NOT NULL,
    round_number INT NOT NULL,
    team_a_id BIGINT,
    team_b_id BIGINT,
    score_a INT,
    score_b INT,
    winner_team_id BIGINT,
    status VARCHAR(20),
    CONSTRAINT chk_round_number CHECK (round_number >= 1)
);

-- Create bracket_round table
CREATE TABLE bracket_round (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tournament_id BIGINT NOT NULL,
    round_number INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_bracket_round_number CHECK (round_number >= 1)
);

-- Create indexes for better query performance
CREATE INDEX idx_tournament_status ON tournament(status);
CREATE INDEX idx_tournament_start_date ON tournament(start_date);
CREATE INDEX idx_tournament_team_tournament_id ON tournament_team(tournament_id);
CREATE INDEX idx_match_tournament_id ON `match`(tournament_id);
CREATE INDEX idx_match_round_number ON `match`(round_number);
CREATE INDEX idx_bracket_round_tournament_id ON bracket_round(tournament_id);
