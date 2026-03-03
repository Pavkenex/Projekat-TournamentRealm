package com.gamehub.tournamentservice.repository;

import com.gamehub.tournamentservice.entity.BracketRound;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BracketRoundRepository extends JpaRepository<BracketRound, Long> {
}
