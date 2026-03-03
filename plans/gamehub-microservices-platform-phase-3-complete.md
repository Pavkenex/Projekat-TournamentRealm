## Phase 3 Complete: Tournament Service Domain (Tournament Lifecycle Core)

Implemented the full tournament core domain in `tournament-service`, including creation, team enrollment with max-team validation, and explicit status lifecycle transitions. Added schema migration, DTO validation, custom exceptions, and unified error responses; all Phase 3 tests pass after independent review and revision cycle.

**Files created/changed:**

- `tournament-service/pom.xml`
- `tournament-service/src/main/resources/application.yml`
- `tournament-service/src/main/resources/db/migration/V1__create_tournament_schema.sql`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/entity/TournamentStatus.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/entity/Tournament.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/entity/TournamentTeam.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/entity/Match.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/entity/BracketRound.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/dto/TournamentCreateRequest.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/dto/TournamentResponse.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/dto/TeamRegistrationRequest.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/dto/TeamRegistrationResponse.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/dto/StatusTransitionRequest.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/repository/TournamentRepository.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/repository/TournamentTeamRepository.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/repository/MatchRepository.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/repository/BracketRoundRepository.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/service/TournamentService.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/controller/TournamentController.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/exception/TournamentNotFoundException.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/exception/TournamentFullException.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/exception/MatchNotFoundException.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/exception/InvalidStatusTransitionException.java`
- `tournament-service/src/main/java/com/gamehub/tournamentservice/exception/GlobalExceptionHandler.java`
- `tournament-service/src/test/resources/application.yml`
- `tournament-service/src/test/java/com/gamehub/tournamentservice/service/TournamentCreationServiceTest.java`
- `tournament-service/src/test/java/com/gamehub/tournamentservice/service/TournamentRegistrationServiceTest.java`
- `tournament-service/src/test/java/com/gamehub/tournamentservice/service/TournamentStatusTransitionServiceTest.java`
- `tournament-service/src/test/java/com/gamehub/tournamentservice/controller/TournamentControllerIT.java`

**Functions created/changed:**

- `TournamentService.createTournament(...)`
- `TournamentService.getTournamentById(...)`
- `TournamentService.registerTeam(...)`
- `TournamentService.updateStatus(...)`
- `TournamentController.createTournament(...)`
- `TournamentController.getTournament(...)`
- `TournamentController.registerTeam(...)`
- `TournamentController.updateStatus(...)`
- `GlobalExceptionHandler.handleTournamentNotFound(...)`
- `GlobalExceptionHandler.handleTournamentFull(...)`
- `GlobalExceptionHandler.handleMatchNotFound(...)`
- `GlobalExceptionHandler.handleInvalidStatusTransition(...)`
- `GlobalExceptionHandler.handleValidationExceptions(...)`

**Tests created/changed:**

- `TournamentCreationServiceTest`
- `TournamentRegistrationServiceTest`
- `TournamentStatusTransitionServiceTest`
- `TournamentControllerIT`

**Review Status:** APPROVED

**Git Commit Message:**
feat: implement tournament lifecycle core domain

- add tournament-service JPA/Flyway schema for tournament, tournament_team, match, and bracket_round
- implement tournament creation and team registration with maxTeams validation
- add explicit status transition workflow OPEN -> IN_PROGRESS -> FINISHED
- add custom exceptions including TournamentFullException and MatchNotFoundException
- unify global exception payload for validation and domain errors
- add unit and integration tests for creation, registration, and status transitions
