package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.entity.BracketRound;
import com.gamehub.tournamentservice.entity.Match;
import com.gamehub.tournamentservice.entity.MatchStatus;
import com.gamehub.tournamentservice.entity.Tournament;
import com.gamehub.tournamentservice.entity.TournamentStatus;
import com.gamehub.tournamentservice.repository.BracketRoundRepository;
import com.gamehub.tournamentservice.repository.MatchRepository;
import com.gamehub.tournamentservice.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TournamentLifecycleService {

    private final TournamentRepository tournamentRepository;
    private final BracketRoundRepository bracketRoundRepository;
    private final MatchRepository matchRepository;

    @Transactional
    public void checkAndCloseTournamentIfFinalCompleted(Long tournamentId) {
        log.debug("Checking if tournament {} should be closed", tournamentId);

        Optional<Tournament> tournamentOpt = tournamentRepository.findById(tournamentId);
        if (tournamentOpt.isEmpty()) {
            log.debug("Tournament {} not found, skipping closure check", tournamentId);
            return;
        }

        Tournament tournament = tournamentOpt.get();
        
        if (tournament.getStatus() == TournamentStatus.FINISHED) {
            log.debug("Tournament {} already finished", tournamentId);
            return;
        }

        // Get the highest round number (final round)
        List<BracketRound> rounds = bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(tournamentId);
        if (rounds.isEmpty()) {
            log.debug("No rounds found for tournament {}", tournamentId);
            return;
        }

        BracketRound finalRound = rounds.get(0);
        Integer finalRoundNumber = finalRound.getRoundNumber();

        // Get all matches in the final round
        List<Match> finalMatches = matchRepository.findByTournamentIdAndRoundNumber(tournamentId, finalRoundNumber);
        
        if (finalMatches.isEmpty()) {
            log.debug("No matches found in final round for tournament {}", tournamentId);
            return;
        }

        // Check if all matches in final round are completed
        boolean allCompleted = finalMatches.stream()
                .allMatch(match -> MatchStatus.COMPLETED.name().equals(match.getStatus()));

        if (allCompleted) {
            log.info("All final round matches completed for tournament {}, closing tournament", tournamentId);
            tournament.setStatus(TournamentStatus.FINISHED);
            tournamentRepository.save(tournament);
            log.info("Tournament {} closed successfully", tournamentId);
        } else {
            log.debug("Not all final matches completed yet for tournament {}", tournamentId);
        }
    }
}
