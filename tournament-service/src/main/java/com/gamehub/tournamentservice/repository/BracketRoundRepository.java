package com.gamehub.tournamentservice.repository;

import com.gamehub.tournamentservice.entity.BracketRound;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BracketRoundRepository extends JpaRepository<BracketRound, Long> {
    List<BracketRound> findByTournamentIdOrderByRoundNumberDesc(Long tournamentId);
    List<BracketRound> findByTournamentId(Long tournamentId);
}
