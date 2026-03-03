package com.gamehub.rewardservice.repository;

import com.gamehub.rewardservice.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByPlayerId(Long playerId);
    boolean existsByPlayerId(Long playerId);
}
