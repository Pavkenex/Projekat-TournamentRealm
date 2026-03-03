package com.gamehub.tournamentservice.repository;

import com.gamehub.tournamentservice.entity.TournamentTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TournamentTeamRepository extends JpaRepository<TournamentTeam, Long> {
    long countByTournamentId(Long tournamentId);
}
