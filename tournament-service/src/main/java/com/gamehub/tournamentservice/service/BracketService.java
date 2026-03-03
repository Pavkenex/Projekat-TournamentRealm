package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.dto.BracketGenerationResponse;
import com.gamehub.tournamentservice.entity.*;
import com.gamehub.tournamentservice.exception.TournamentNotFoundException;
import com.gamehub.tournamentservice.repository.BracketRoundRepository;
import com.gamehub.tournamentservice.repository.MatchRepository;
import com.gamehub.tournamentservice.repository.TournamentRepository;
import com.gamehub.tournamentservice.repository.TournamentTeamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BracketService {

    private final TournamentRepository tournamentRepository;
    private final TournamentTeamRepository tournamentTeamRepository;
    private final BracketRoundRepository bracketRoundRepository;
    private final MatchRepository matchRepository;

    @Transactional
    public BracketGenerationResponse generateBracket(Long tournamentId) {
        log.debug("Generating bracket for tournament {}", tournamentId);

        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new TournamentNotFoundException("Tournament not found with id: " + tournamentId));

        // Check if tournament is in OPEN status
        if (tournament.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException(
                    "Bracket can only be generated for tournaments in OPEN status. Current status: " + tournament.getStatus());
        }

        // Check if bracket already exists (idempotent check)
        List<BracketRound> existingRounds = bracketRoundRepository.findByTournamentId(tournamentId);
        if (!existingRounds.isEmpty()) {
            throw new IllegalStateException(
                    "Bracket already exists for tournament " + tournamentId + ". Cannot regenerate bracket.");
        }

        // Use deterministic ordering for team selection
        List<TournamentTeam> approvedTeams = tournamentTeamRepository.findByTournamentIdAndApprovedTrueOrderByIdAsc(tournamentId);

        if (approvedTeams.size() < 2) {
            throw new IllegalStateException(
                    "At least 2 approved teams are required to generate a bracket. Found: " + approvedTeams.size());
        }

        int teamCount = approvedTeams.size();
        
        if (!isPowerOfTwo(teamCount)) {
            throw new IllegalStateException(
                    "Team count must be a power of two (2, 4, 8, 16, ...). Found: " + teamCount);
        }
        int totalRounds = calculateRounds(teamCount);
        int totalMatches = 0;

        log.debug("Creating bracket with {} teams, {} rounds", teamCount, totalRounds);

        List<Long> currentRoundTeams = new ArrayList<>();
        for (TournamentTeam team : approvedTeams) {
            currentRoundTeams.add(team.getTeamId());
        }

        // Generate rounds and matches
        for (int roundNum = 1; roundNum <= totalRounds; roundNum++) {
            BracketRound round = new BracketRound();
            round.setTournamentId(tournamentId);
            round.setRoundNumber(roundNum);
            round.setCreatedAt(LocalDateTime.now());
            bracketRoundRepository.save(round);

            List<Long> nextRoundTeams = new ArrayList<>();
            int matchesInRound = currentRoundTeams.size() / 2;

            for (int i = 0; i < matchesInRound; i++) {
                Match match = new Match();
                match.setTournamentId(tournamentId);
                match.setRoundNumber(roundNum);
                match.setTeamAId(currentRoundTeams.get(i * 2));
                match.setTeamBId(currentRoundTeams.get(i * 2 + 1));
                match.setStatus(MatchStatus.SCHEDULED.name());
                matchRepository.save(match);
                totalMatches++;

                // Placeholder for next round (will be filled when match completes)
                nextRoundTeams.add(null);
            }

            currentRoundTeams = nextRoundTeams;
        }

        // Update tournament status to IN_PROGRESS
        tournament.setStatus(TournamentStatus.IN_PROGRESS);
        tournamentRepository.save(tournament);

        BracketGenerationResponse response = new BracketGenerationResponse();
        response.setTournamentId(tournamentId);
        response.setTotalRounds(totalRounds);
        response.setTotalMatches(totalMatches);
        response.setMessage("Bracket generated successfully with " + teamCount + " teams");

        log.debug("Bracket generation complete: {} rounds, {} matches", totalRounds, totalMatches);
        return response;
    }

    private int calculateRounds(int teamCount) {
        // Calculate log2(teamCount) rounded up to get number of rounds
        return (int) Math.ceil(Math.log(teamCount) / Math.log(2));
    }

    private boolean isPowerOfTwo(int n) {
        // A number is a power of two if it has exactly one bit set
        // n & (n-1) will be 0 for powers of two (and only powers of two)
        return n > 0 && (n & (n - 1)) == 0;
    }
}
