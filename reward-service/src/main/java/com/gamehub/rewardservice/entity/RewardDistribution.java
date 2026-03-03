package com.gamehub.rewardservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "reward_distribution")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RewardDistribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reward_id", nullable = false)
    private Long rewardId;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    public RewardDistribution(Long rewardId, Long playerId, BigDecimal amount) {
        this.rewardId = rewardId;
        this.playerId = playerId;
        this.amount = amount;
    }
}
