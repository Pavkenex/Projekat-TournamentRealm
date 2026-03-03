package com.gamehub.rewardservice.repository;

import com.gamehub.rewardservice.entity.Reward;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RewardRepository extends JpaRepository<Reward, Long> {
    Optional<Reward> findByTournamentId(Long tournamentId);
    
    /**
     * Find reward by ID with pessimistic write lock to prevent concurrent distributions.
     * This ensures only one transaction can read and modify the reward at a time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reward r WHERE r.id = :id")
    Optional<Reward> findByIdWithLock(@Param("id") Long id);
}
