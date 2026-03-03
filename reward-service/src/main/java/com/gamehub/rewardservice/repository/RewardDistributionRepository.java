package com.gamehub.rewardservice.repository;

import com.gamehub.rewardservice.entity.RewardDistribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RewardDistributionRepository extends JpaRepository<RewardDistribution, Long> {
    List<RewardDistribution> findByRewardId(Long rewardId);
}
