package com.gamehub.tournamentservice.repository;

import com.gamehub.tournamentservice.entity.TournamentTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TournamentTeamRepository extends JpaRepository<TournamentTeam, Long> {
    long countByTournamentId(Long tournamentId);
    List<TournamentTeam> findByTournamentIdAndApprovedTrue(Long tournamentId);
    List<TournamentTeam> findByTournamentIdAndApprovedTrueOrderByIdAsc(Long tournamentId);
    Optional<TournamentTeam> findByTournamentIdAndTeamId(Long idTournament, Long teamId);
}
