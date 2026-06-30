package com.gamehub.tournamentservice.service;

import com.gamehub.tournamentservice.dto.StatusTransitionRequest;
import com.gamehub.tournamentservice.dto.TeamRegistrationRequest;
import com.gamehub.tournamentservice.dto.TeamRegistrationResponse;
import com.gamehub.tournamentservice.dto.TournamentCreateRequest;
import com.gamehub.tournamentservice.dto.TournamentResponse;
import com.gamehub.tournamentservice.entity.Tournament;
import com.gamehub.tournamentservice.entity.TournamentStatus;
import com.gamehub.tournamentservice.entity.TournamentTeam;
import com.gamehub.tournamentservice.exception.InvalidStatusTransitionException;
import com.gamehub.tournamentservice.exception.ServiceUnavailableException;
import com.gamehub.tournamentservice.exception.TournamentFullException;
import com.gamehub.tournamentservice.exception.TournamentNotFoundException;
import com.gamehub.tournamentservice.repository.TournamentRepository;
import com.gamehub.tournamentservice.repository.TournamentTeamRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final TournamentTeamRepository tournamentTeamRepository;
    private final TournamentLifecycleService tournamentLifecycleService;

    @Transactional
    @Retry(name = "tournamentService", fallbackMethod = "createTournamentFallback")
    public TournamentResponse createTournament(TournamentCreateRequest request) {
        log.debug("Creating tournament: {}", request.getName());
        Tournament tournament = new Tournament();
        tournament.setName(request.getName());
        tournament.setGameName(request.getGameName());
        tournament.setStartDate(request.getStartDate());
        tournament.setStatus(TournamentStatus.OPEN);
        tournament.setMaxTeams(request.getMaxTeams());
        tournament.setPrizePool(request.getPrizePool());

        Tournament saved = tournamentRepository.save(tournament);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    @CircuitBreaker(name = "tournamentService", fallbackMethod = "getTournamentByIdFallback")
    public TournamentResponse getTournamentById(Long id) {
        log.debug("Fetching tournament by id: {}", id);
        Tournament tournament = tournamentRepository.findById(id)
                .orElseThrow(() -> new TournamentNotFoundException("Tournament not found with id: " + id));
        return mapToResponse(tournament);
    }

    @Transactional
    @Retry(name = "tournamentService", fallbackMethod = "registerTeamFallback")
    public TeamRegistrationResponse registerTeam(Long tournamentId, TeamRegistrationRequest request) {
        log.debug("Registering team {} to tournament {}", request.getTeamId(), tournamentId);
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new TournamentNotFoundException("Tournament not found with id: " + tournamentId));

        long currentTeamCount = tournamentTeamRepository.countByTournamentId(tournamentId);
        if (currentTeamCount >= tournament.getMaxTeams()) {
            throw new TournamentFullException("Tournament is full. Maximum teams: " + tournament.getMaxTeams());
        }

        TournamentTeam tournamentTeam = new TournamentTeam();
        tournamentTeam.setTournament(tournament);
        tournamentTeam.setTeamId(request.getTeamId());
        tournamentTeam.setApproved(false);

        TournamentTeam saved = tournamentTeamRepository.save(tournamentTeam);
        return mapToRegistrationResponse(saved);
    }

    @Transactional
    @Retry(name = "tournamentService", fallbackMethod = "updateStatusFallback")
    public TournamentResponse updateStatus(Long tournamentId, StatusTransitionRequest request) {
        log.debug("Updating tournament {} status to {}", tournamentId, request.getStatus());
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new TournamentNotFoundException("Tournament not found with id: " + tournamentId));

        TournamentStatus currentStatus = tournament.getStatus();
        TournamentStatus newStatus = request.getStatus();

        // Validate transition
        if (!isValidTransition(currentStatus, newStatus)) {
            throw new InvalidStatusTransitionException(
                    "Invalid status transition from " + currentStatus + " to " + newStatus);
        }

        tournament.setStatus(newStatus);
        Tournament updated = tournamentRepository.save(tournament);
        return mapToResponse(updated);
    }
    @Transactional
    public TeamRegistrationResponse approveTeam(Long idTournament, Long teamId) {
        log.debug("Approving team {} for tournament {}", teamId, idTournament);
        TournamentTeam tournamentTeam = tournamentTeamRepository.findByTournamentIdAndTeamId(idTournament, teamId)
                .orElseThrow(() -> new TournamentNotFoundException(
                        "Team " + teamId + " not found in tournament " + idTournament));
        tournamentTeam.setApproved(true);
        return mapToRegistrationResponse(tournamentTeamRepository.save(tournamentTeam)) ;
    }

    // Fallback methods
    private TournamentResponse createTournamentFallback(TournamentCreateRequest request, Exception e) {
        log.error("Failed to create tournament after retries: {}", request.getName(), e);
        throw new ServiceUnavailableException("Tournament creation temporarily unavailable. Please try again later.", e);
    }

    private TournamentResponse getTournamentByIdFallback(Long id, Exception e) {
        log.error("Failed to fetch tournament {} due to circuit breaker", id, e);
        // Preserve domain exceptions - re-throw them as-is
        if (e instanceof TournamentNotFoundException) {
            throw (TournamentNotFoundException) e;
        }
        throw new ServiceUnavailableException("Tournament service temporarily unavailable. Please try again later.", e);
    }

    private TeamRegistrationResponse registerTeamFallback(Long tournamentId, TeamRegistrationRequest request, Exception e) {
        log.error("Failed to register team {} to tournament {} after retries", request.getTeamId(), tournamentId, e);
        // Preserve domain exceptions
        if (e instanceof TournamentNotFoundException) {
            throw (TournamentNotFoundException) e;
        }
        if (e instanceof TournamentFullException) {
            throw (TournamentFullException) e;
        }
        throw new ServiceUnavailableException("Team registration temporarily unavailable. Please try again later.", e);
    }

    private TournamentResponse updateStatusFallback(Long tournamentId, StatusTransitionRequest request, Exception e) {
        log.error("Failed to update tournament {} status after retries", tournamentId, e);
        // Preserve domain exceptions
        if (e instanceof TournamentNotFoundException) {
            throw (TournamentNotFoundException) e;
        }
        if (e instanceof InvalidStatusTransitionException) {
            throw (InvalidStatusTransitionException) e;
        }
        throw new ServiceUnavailableException("Tournament status update temporarily unavailable. Please try again later.", e);
    }

    private boolean isValidTransition(TournamentStatus current, TournamentStatus target) {
        // Allow staying in the same status
        if (current == target) {
            return true;
        }

        // Valid transitions: OPEN -> IN_PROGRESS, IN_PROGRESS -> FINISHED
        return switch (current) {
            case OPEN -> target == TournamentStatus.IN_PROGRESS;
            case IN_PROGRESS -> target == TournamentStatus.FINISHED;
            case FINISHED -> false; // No transitions allowed from FINISHED
        };
    }

    private TournamentResponse mapToResponse(Tournament tournament) {
        TournamentResponse response = new TournamentResponse();
        response.setId(tournament.getId());
        response.setName(tournament.getName());
        response.setGameName(tournament.getGameName());
        response.setStartDate(tournament.getStartDate());
        response.setStatus(tournament.getStatus());
        response.setMaxTeams(tournament.getMaxTeams());
        response.setPrizePool(tournament.getPrizePool());
        return response;
    }

    private TeamRegistrationResponse mapToRegistrationResponse(TournamentTeam tournamentTeam) {
        TeamRegistrationResponse response = new TeamRegistrationResponse();
        response.setId(tournamentTeam.getId());
        response.setTournamentId(tournamentTeam.getTournament().getId());
        response.setTeamId(tournamentTeam.getTeamId());
        response.setApproved(tournamentTeam.getApproved());
        return response;
    }

    @Transactional(readOnly = true)
    public boolean isWinnerPlayer(Long tournamentId, Long playerId) {
        return tournamentLifecycleService.isWinnerPlayer(tournamentId, playerId);
    }


}
