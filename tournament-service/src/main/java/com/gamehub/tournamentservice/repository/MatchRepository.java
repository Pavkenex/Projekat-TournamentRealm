package com.gamehub.tournamentservice.repository;

import com.gamehub.tournamentservice.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MatchRepository extends JpaRepository<Match, Long> {
    List<Match> findByTournamentIdAndRoundNumber(Long tournamentId, Integer roundNumber);
    List<Match> findByTournamentIdAndRoundNumberOrderById(Long tournamentId, Integer roundNumber);
}
