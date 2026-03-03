-- Wallet table
CREATE TABLE wallet (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    player_id BIGINT NOT NULL UNIQUE,
    balance DECIMAL(19, 2) NOT NULL DEFAULT 0.00,
    INDEX idx_wallet_player (player_id)
);

-- Transaction table
CREATE TABLE transaction (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    type VARCHAR(20) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (wallet_id) REFERENCES wallet(id) ON DELETE CASCADE,
    INDEX idx_transaction_wallet (wallet_id),
    INDEX idx_transaction_created_at (created_at)
);

-- Reward table
CREATE TABLE reward (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tournament_id BIGINT NOT NULL UNIQUE,
    total_amount DECIMAL(19, 2) NOT NULL,
    distributed BOOLEAN NOT NULL DEFAULT FALSE,
    INDEX idx_reward_tournament (tournament_id)
);

-- Reward distribution table
CREATE TABLE reward_distribution (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reward_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    FOREIGN KEY (reward_id) REFERENCES reward(id) ON DELETE CASCADE,
    INDEX idx_distribution_reward (reward_id),
    INDEX idx_distribution_player (player_id)
);
