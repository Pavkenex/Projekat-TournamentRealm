package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.client.PlayerServiceClient;
import com.gamehub.tournamentservice.client.RewardServiceClient;
import com.gamehub.tournamentservice.client.dto.DistributeRewardRequest;
import com.gamehub.tournamentservice.client.dto.InitializeRewardRequest;
import com.gamehub.tournamentservice.client.dto.RewardResponse;
import com.gamehub.tournamentservice.client.dto.TeamLookupResponse;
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

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TournamentLifecycleService {

    private final TournamentRepository tournamentRepository;
    private final BracketRoundRepository bracketRoundRepository;
    private final MatchRepository matchRepository;
    private final PlayerServiceClient playerServiceClient;
    private final RewardServiceClient rewardServiceClient;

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

            triggerRewardDistribution(tournament, finalMatches);
            log.info("Tournament {} closed successfully", tournamentId);
        } else {
            log.debug("Not all final matches completed yet for tournament {}", tournamentId);
        }
    }

    @Transactional(readOnly = true)
    public boolean isWinnerPlayer(Long tournamentId, Long playerId) {
        Tournament tournament = tournamentRepository.findById(tournamentId).orElse(null);
        if (tournament == null) {
            return false;
        }

        List<BracketRound> rounds = bracketRoundRepository.findByTournamentIdOrderByRoundNumberDesc(tournamentId);
        if (rounds.isEmpty()) {
            return false;
        }

        Integer finalRoundNumber = rounds.get(0).getRoundNumber();
        List<Match> finalMatches = matchRepository.findByTournamentIdAndRoundNumber(tournamentId, finalRoundNumber);
        if (finalMatches.isEmpty()) {
            return false;
        }

        Match championMatch = finalMatches.stream()
                .max(Comparator.comparing(Match::getId))
                .orElse(null);

        if (championMatch == null || championMatch.getWinnerTeamId() == null) {
            return false;
        }

        try {
            TeamLookupResponse winningTeam = playerServiceClient.getTeamById(championMatch.getWinnerTeamId());
            return winningTeam != null && playerId.equals(winningTeam.getOwnerId());
        } catch (Exception ex) {
            log.warn("Failed winner verification for tournament {} and player {}: {}",
                    tournamentId, playerId, ex.getMessage());
            return false;
        }
    }

    private void triggerRewardDistribution(Tournament tournament, List<Match> finalMatches) {
        try {
            Match championMatch = finalMatches.stream()
                    .max(Comparator.comparing(Match::getId))
                    .orElse(null);

            if (championMatch == null || championMatch.getWinnerTeamId() == null) {
                log.warn("Cannot trigger reward for tournament {} - winner team is missing", tournament.getId());
                return;
            }

            TeamLookupResponse winnerTeam = playerServiceClient.getTeamById(championMatch.getWinnerTeamId());
            if (winnerTeam == null || winnerTeam.getOwnerId() == null) {
                log.warn("Cannot trigger reward for tournament {} - winner player is missing", tournament.getId());
                return;
            }

            RewardResponse reward = rewardServiceClient.initializeReward(
                    new InitializeRewardRequest(tournament.getId(), tournament.getPrizePool())
            );

            if (reward == null || reward.getId() == null) {
                log.warn("Cannot trigger reward distribution for tournament {} - reward id is missing", tournament.getId());
                return;
            }

            rewardServiceClient.distributeReward(new DistributeRewardRequest(reward.getId(), winnerTeam.getOwnerId()));
        } catch (Exception ex) {
            log.warn("Reward distribution trigger failed for tournament {}: {}", tournament.getId(), ex.getMessage());
        }
    }
}
