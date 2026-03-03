## Phase 2 Complete: Player Service Domain (Players, Teams, Membership, Stats)

Implemented full Player Service domain for registration, team management, and stat tracking with deterministic rank calculation. Added DB schema migration, REST APIs, validation, and exception handling, then fixed integration-test execution and endpoint binding issues so all required tests pass.

**Files created/changed:**

- `player-service/pom.xml`
- `player-service/src/main/resources/application.yml`
- `player-service/src/main/resources/db/migration/V1__player_schema.sql`
- `player-service/src/test/resources/application-test.yml`
- `player-service/src/main/java/com/gamehub/playerservice/entity/Player.java`
- `player-service/src/main/java/com/gamehub/playerservice/entity/Team.java`
- `player-service/src/main/java/com/gamehub/playerservice/entity/TeamMember.java`
- `player-service/src/main/java/com/gamehub/playerservice/entity/PlayerStats.java`
- `player-service/src/main/java/com/gamehub/playerservice/repository/PlayerRepository.java`
- `player-service/src/main/java/com/gamehub/playerservice/repository/TeamRepository.java`
- `player-service/src/main/java/com/gamehub/playerservice/repository/TeamMemberRepository.java`
- `player-service/src/main/java/com/gamehub/playerservice/repository/PlayerStatsRepository.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/PlayerRegistrationRequest.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/PlayerResponse.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/TeamCreateRequest.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/TeamResponse.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/JoinTeamRequest.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/TeamMemberResponse.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/PlayerStatsResponse.java`
- `player-service/src/main/java/com/gamehub/playerservice/dto/UpdateStatsRequest.java`
- `player-service/src/main/java/com/gamehub/playerservice/service/PlayerService.java`
- `player-service/src/main/java/com/gamehub/playerservice/service/TeamService.java`
- `player-service/src/main/java/com/gamehub/playerservice/service/PlayerStatsService.java`
- `player-service/src/main/java/com/gamehub/playerservice/controller/PlayerController.java`
- `player-service/src/main/java/com/gamehub/playerservice/controller/TeamController.java`
- `player-service/src/main/java/com/gamehub/playerservice/controller/PlayerStatsController.java`
- `player-service/src/main/java/com/gamehub/playerservice/exception/PlayerNotFoundException.java`
- `player-service/src/main/java/com/gamehub/playerservice/exception/ErrorResponse.java`
- `player-service/src/main/java/com/gamehub/playerservice/exception/ValidationErrorResponse.java`
- `player-service/src/main/java/com/gamehub/playerservice/exception/GlobalExceptionHandler.java`
- `player-service/src/test/java/com/gamehub/playerservice/service/PlayerRegistrationServiceTest.java`
- `player-service/src/test/java/com/gamehub/playerservice/service/TeamMembershipServiceTest.java`
- `player-service/src/test/java/com/gamehub/playerservice/service/PlayerStatsServiceTest.java`
- `player-service/src/test/java/com/gamehub/playerservice/controller/PlayerControllerIT.java`

**Functions created/changed:**

- `PlayerService.registerPlayer(...)`
- `PlayerService.getPlayerById(...)`
- `TeamService.createTeam(...)`
- `TeamService.joinTeam(...)`
- `TeamService.getTeamById(...)`
- `PlayerStatsService.getStatsByPlayerId(...)`
- `PlayerStatsService.updateStats(...)`
- `PlayerController.registerPlayer(...)`
- `PlayerController.getPlayerById(...)`
- `TeamController.createTeam(...)`
- `TeamController.joinTeam(...)`
- `TeamController.getTeamById(...)`
- `PlayerStatsController.getPlayerStats(...)`
- `PlayerStatsController.updateStats(...)`
- `GlobalExceptionHandler.handlePlayerNotFoundException(...)`
- `GlobalExceptionHandler.handleIllegalStateException(...)`
- `GlobalExceptionHandler.handleValidationExceptions(...)`

**Tests created/changed:**

- `PlayerRegistrationServiceTest`
- `TeamMembershipServiceTest`
- `PlayerStatsServiceTest`
- `PlayerControllerIT`

**Review Status:** APPROVED

**Git Commit Message:**
feat: implement player domain with teams and stats

- add player-service JPA/Flyway schema for player, team, team_member, and player_stats
- implement registration, team creation/join, stats retrieval, and match stats updates
- enforce team membership invariant and deterministic rank recalculation logic
- add DTO validation and global exception handling with consistent error payloads
- configure surefire to execute integration tests including PlayerControllerIT
- add service and integration tests with all required phase-2 scenarios passing
