package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.client.PlayerServiceClient;
import com.gamehub.tournamentservice.client.dto.TeamLookupResponse;
import com.gamehub.tournamentservice.client.dto.UpdatePlayerStatsRequest;
import com.gamehub.tournamentservice.dto.MatchCompletionRequest;
import com.gamehub.tournamentservice.dto.MatchResponse;
import com.gamehub.tournamentservice.entity.Match;
import com.gamehub.tournamentservice.entity.MatchStatus;
import com.gamehub.tournamentservice.exception.MatchNotFoundException;
import com.gamehub.tournamentservice.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchService {

    private final MatchRepository matchRepository;
    private final TournamentLifecycleService tournamentLifecycleService;
    private final PlayerServiceClient playerServiceClient;

    @Transactional
    public MatchResponse completeMatch(Long matchId, MatchCompletionRequest request) {
        log.debug("Completing match {} with scores A:{} B:{}", matchId, request.getScoreA(), request.getScoreB());

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException("Match not found with id: " + matchId));

        if (MatchStatus.COMPLETED.name().equals(match.getStatus())) {
            throw new IllegalStateException("Match " + matchId + " is already completed");
        }

        // Validate both participants are present
        if (match.getTeamAId() == null || match.getTeamBId() == null) {
            throw new IllegalStateException("Cannot complete match " + matchId + 
                    " - both participants must be present");
        }

        if (request.getScoreA().equals(request.getScoreB())) {
            throw new IllegalArgumentException("Tie games are not allowed in knockout tournaments");
        }

        // Set scores
        match.setScoreA(request.getScoreA());
        match.setScoreB(request.getScoreB());

        // Determine winner
        Long winnerTeamId = request.getScoreA() > request.getScoreB() 
                ? match.getTeamAId() 
                : match.getTeamBId();
        match.setWinnerTeamId(winnerTeamId);

        // Update status
        match.setStatus(MatchStatus.COMPLETED.name());

        Match savedMatch = matchRepository.save(match);
        log.debug("Match {} completed, winner: team {}", matchId, winnerTeamId);

        // Propagate winner to next round
        propagateWinnerToNextRound(savedMatch, winnerTeamId);

        notifyPlayersStats(savedMatch, winnerTeamId);

        // Check if tournament should be closed
        tournamentLifecycleService.checkAndCloseTournamentIfFinalCompleted(match.getTournamentId());

        return mapToResponse(savedMatch);
    }

    private void propagateWinnerToNextRound(Match completedMatch, Long winnerTeamId) {
        Long tournamentId = completedMatch.getTournamentId();
        Integer currentRound = completedMatch.getRoundNumber();
        
        // Get all matches in current round ordered by ID
        List<Match> currentRoundMatches = matchRepository
                .findByTournamentIdAndRoundNumberOrderById(tournamentId, currentRound);
        
        // Find index of completed match
        int matchIndex = -1;
        for (int i = 0; i < currentRoundMatches.size(); i++) {
            if (currentRoundMatches.get(i).getId().equals(completedMatch.getId())) {
                matchIndex = i;
                break;
            }
        }
        
        if (matchIndex == -1) {
            log.warn("Could not find match {} in current round matches", completedMatch.getId());
            return;
        }
        
        // Check if there is a next round
        Integer nextRound = currentRound + 1;
        List<Match> nextRoundMatches = matchRepository
                .findByTournamentIdAndRoundNumberOrderById(tournamentId, nextRound);
        
        if (nextRoundMatches.isEmpty()) {
            log.debug("No next round found - match {} is in final round", completedMatch.getId());
            return;
        }
        
        // Calculate next round match index and slot
        int nextMatchIndex = matchIndex / 2;
        
        if (nextMatchIndex >= nextRoundMatches.size()) {
            log.warn("Next match index {} out of bounds for {} next round matches", 
                    nextMatchIndex, nextRoundMatches.size());
            return;
        }
        
        Match nextMatch = nextRoundMatches.get(nextMatchIndex);
        
        // If match index is even, winner goes to teamA; if odd, to teamB
        if (matchIndex % 2 == 0) {
            nextMatch.setTeamAId(winnerTeamId);
            log.info("Propagating winner team {} from match {} to match {} (teamA)", 
                    winnerTeamId, completedMatch.getId(), nextMatch.getId());
        } else {
            nextMatch.setTeamBId(winnerTeamId);
            log.info("Propagating winner team {} from match {} to match {} (teamB)", 
                    winnerTeamId, completedMatch.getId(), nextMatch.getId());
        }
        
        matchRepository.save(nextMatch);
    }

    private void notifyPlayersStats(Match match, Long winnerTeamId) {
        updateTeamOwnerStats(match.getId(), match.getTeamAId(), winnerTeamId.equals(match.getTeamAId()),
                match.getScoreA(), match.getScoreB());
        updateTeamOwnerStats(match.getId(), match.getTeamBId(), winnerTeamId.equals(match.getTeamBId()),
                match.getScoreB(), match.getScoreA());
    }

    private void updateTeamOwnerStats(Long matchId, Long teamId, boolean won, Integer kills, Integer deaths) {
        try {
            TeamLookupResponse team = playerServiceClient.getTeamById(teamId);
            if (team == null || team.getOwnerId() == null) {
                log.warn("Skipping stats update for team {} in match {} - owner not found", teamId, matchId);
                return;
            }
            playerServiceClient.updatePlayerStats(new UpdatePlayerStatsRequest(team.getOwnerId(), won, kills, deaths));
        } catch (Exception ex) {
            log.warn("Failed to update player stats for team {} in match {}: {}", teamId, matchId, ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public MatchResponse getMatchById(Long matchId) {
        log.debug("Fetching match {}", matchId);
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException("Match not found with id: " + matchId));
        return mapToResponse(match);
    }

    private MatchResponse mapToResponse(Match match) {
        MatchResponse response = new MatchResponse();
        response.setId(match.getId());
        response.setTournamentId(match.getTournamentId());
        response.setRoundNumber(match.getRoundNumber());
        response.setTeamAId(match.getTeamAId());
        response.setTeamBId(match.getTeamBId());
        response.setScoreA(match.getScoreA());
        response.setScoreB(match.getScoreB());
        response.setWinnerTeamId(match.getWinnerTeamId());
        response.setStatus(match.getStatus());
        return response;
    }
}
