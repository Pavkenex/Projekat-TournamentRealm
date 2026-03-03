# Plan: GameHub Microservice Platform for Gaming Tournaments

**Created:** 2026-03-03
**Status:** Ready for Atlas Execution

## Summary

This plan delivers a full Spring-based microservice backend for gaming tournaments using a distributed architecture with independent databases per service, Eureka discovery, Config Server, and API Gateway with JWT security. Implementation is split into incremental phases so each subsystem is validated with focused tests before integration. Core domain logic includes player/team/stat management, tournament lifecycle with bracket/match orchestration, and wallet-based reward distribution with transactional safety. The final phases cover containerization, centralized configuration, and end-to-end API scenario verification via Postman.

## Context & Analysis

**Relevant Files:**

- `pom.xml` (root): parent dependency management (Spring Boot, Cloud BOM), shared plugin versions.
- `docker-compose.yml`: orchestrates infra services, microservices, and three DB containers.
- `config-repo/*.yml`: centralized service configs consumed by Config Server.
- `naming-server/src/main/java/.../NamingServerApplication.java`: Eureka server bootstrap.
- `config-server/src/main/java/.../ConfigServerApplication.java`: Config Server bootstrap.
- `api-gateway/src/main/java/.../GatewayApplication.java`: gateway runtime entrypoint.
- `api-gateway/src/main/java/.../security/JwtAuthenticationFilter.java`: custom JWT extraction/validation.
- `api-gateway/src/main/java/.../security/SecurityConfig.java`: role-based route authorization.
- `player-service/src/main/java/.../player/{entity,repository,service,controller}/*`: player domain.
- `player-service/src/main/java/.../team/{entity,repository,service,controller}/*`: team domain.
- `player-service/src/main/java/.../stats/{entity,repository,service,controller}/*`: statistics domain.
- `tournament-service/src/main/java/.../tournament/{entity,repository,service,controller}/*`: tournament domain.
- `tournament-service/src/main/java/.../match/{entity,repository,service,controller}/*`: match lifecycle.
- `tournament-service/src/main/java/.../bracket/{entity,repository,service}/*`: bracket generation logic.
- `reward-service/src/main/java/.../wallet/{entity,repository,service,controller}/*`: wallet operations.
- `reward-service/src/main/java/.../reward/{entity,repository,service,controller}/*`: reward distribution domain.
- `*/src/main/java/.../client/*FeignClient.java`: inter-service communication contracts.
- `*/src/main/java/.../exception/*`: custom exceptions + global handlers.
- `*/src/test/java/.../*`: unit/integration tests by module.
- `postman/GameHub.postman_collection.json`: API flow test collection.

**Key Functions/Classes:**

- `AuthService.registerPlayer(...)` in player-service: registration + initial stats bootstrap.
- `TeamService.joinTeam(...)` in player-service: membership checks and team-join invariants.
- `PlayerStatsService.applyMatchResult(...)` in player-service: stats mutation and rank recalculation.
- `TournamentService.createTournament(...)` in tournament-service: ADMIN-only creation.
- `TournamentService.registerTeam(...)` in tournament-service: max-team validation.
- `BracketService.generateKnockoutBracket(...)` in tournament-service: round/match generation.
- `MatchService.finishMatch(...)` in tournament-service: winner selection + downstream notifications.
- `TournamentLifecycleService.closeTournamentIfFinalCompleted(...)` in tournament-service: auto-finish.
- `RewardDistributionService.distributePrize(...)` in reward-service: payout orchestration.
- `WalletService.credit(...)` and `TransactionService.record(...)` in reward-service: ledger consistency.
- `JwtAuthenticationFilter.doFilterInternal(...)` in api-gateway: JWT parsing and auth context.
- `GlobalExceptionHandler` (all services): standardized error response model.

**Dependencies:**

- Spring Boot: core runtime for each service.
- Spring Web + Validation: REST APIs and DTO validation.
- Spring Data JPA: persistence layer per microservice DB.
- Spring Security: gateway access control.
- Spring Cloud Gateway: API routing edge service.
- Spring Cloud Netflix Eureka: service registration/discovery.
- Spring Cloud Config: centralized configuration.
- OpenFeign: service-to-service communication.
- MySQL or PostgreSQL drivers: per-service databases.
- Flyway/Liquibase (recommended): schema migration consistency.
- JUnit 5 + Mockito + Testcontainers (recommended): robust testing.

**Patterns & Conventions:**

- Database-per-service isolation, no cross-database relations.
- Layered structure (`controller` → `service` → `repository` → `entity`).
- DTO-driven request/response contracts with `@Valid` checks.
- Domain exceptions mapped via `@RestControllerAdvice`.
- Feign interfaces for all inter-service calls, optional fallback for resilience.
- Transactional boundaries in write-critical flows (`@Transactional`).
- Idempotency checks for financial operations (double payout protection).

## Implementation Phases

### Phase 1: Bootstrap Multi-Module Skeleton & Infra Foundations

**Objective:** Establish project structure with all required services and baseline Spring Cloud infrastructure.

**Files to Modify/Create:**

- `pom.xml` (root aggregator + dependency management).
- `naming-server/pom.xml`, `NamingServerApplication.java`, `application.yml`.
- `config-server/pom.xml`, `ConfigServerApplication.java`, `application.yml`.
- `api-gateway/pom.xml`, `GatewayApplication.java`, `application.yml`.
- `player-service/pom.xml`, `PlayerServiceApplication.java`, `application.yml`.
- `tournament-service/pom.xml`, `TournamentServiceApplication.java`, `application.yml`.
- `reward-service/pom.xml`, `RewardServiceApplication.java`, `application.yml`.
- `README.md` with startup prerequisites and architecture notes.

**Tests to Write:**

- `ContextLoadsTest` in each module: verifies startup context.
- `EurekaRegistrationSmokeTest`: confirms service registration metadata loads.

**Steps:**

1. Write failing context-load tests for each module.
2. Run tests (expect fail due to missing bootstraps).
3. Create module scaffolding and minimal application classes.
4. Add Eureka/Config/Gateway dependencies and base configs.
5. Re-run tests until all contexts pass and lint/build are clean.

**Acceptance Criteria:**

- [ ] All six services start independently.
- [ ] Modules are resolvable from root build.
- [ ] Services are configured to use Config Server and Eureka.
- [ ] All phase tests pass.

---

### Phase 2: Player Service Domain (Players, Teams, Membership, Stats)

**Objective:** Implement complete Player Service schema and core operations including rank calculations.

**Files to Modify/Create:**

- `player-service/src/main/java/.../player/entity/Player.java`.
- `player-service/src/main/java/.../team/entity/Team.java`.
- `player-service/src/main/java/.../team/entity/TeamMember.java`.
- `player-service/src/main/java/.../stats/entity/PlayerStats.java`.
- Corresponding repositories, DTOs, mappers, services, controllers.
- `player-service/src/main/resources/db/migration/V1__player_schema.sql`.
- `player-service/src/main/java/.../exception/{PlayerNotFoundException,GlobalExceptionHandler}.java`.

**Tests to Write:**

- `PlayerRegistrationServiceTest`: creates player + initial stats.
- `TeamMembershipServiceTest`: rejects duplicate membership and invalid joins.
- `PlayerStatsServiceTest`: applies match updates and recalculates rank points.
- `PlayerControllerIT`: REST contract tests for registration/team/stats endpoints.

**Steps:**

1. Add failing tests for registration, team creation, join-team, stats update.
2. Define entities and migrations for `player`, `team`, `team_member`, `player_stats`.
3. Implement repository and service logic with validation invariants.
4. Expose REST endpoints with DTO validation and error mapping.
5. Execute test suite and refactor for clarity/performance.

**Acceptance Criteria:**

- [ ] Required 4+ tables exist and are migrated automatically.
- [ ] Player registration, team creation, and team joining work with validations.
- [ ] Stats update endpoint supports match-driven updates.
- [ ] Rank recalculation logic is deterministic and tested.

---

### Phase 3: Tournament Service Domain (Tournament Lifecycle Core)

**Objective:** Implement tournament creation, team enrollment, and lifecycle status transitions.

**Files to Modify/Create:**

- `tournament-service/src/main/java/.../tournament/entity/Tournament.java`.
- `tournament-service/src/main/java/.../tournament/entity/TournamentTeam.java`.
- `tournament-service/src/main/java/.../match/entity/Match.java`.
- `tournament-service/src/main/java/.../bracket/entity/BracketRound.java`.
- Repositories, DTOs, services, controllers.
- `tournament-service/src/main/resources/db/migration/V1__tournament_schema.sql`.
- `tournament-service/src/main/java/.../exception/{TournamentFullException,MatchNotFoundException,GlobalExceptionHandler}.java`.

**Tests to Write:**

- `TournamentCreationServiceTest`: ADMIN-only creation semantics.
- `TournamentRegistrationServiceTest`: max team checks + duplicate registration handling.
- `TournamentControllerIT`: open endpoints and validation behavior.

**Steps:**

1. Write failing tests for creation and enrollment constraints.
2. Implement entities and schema for required four tables.
3. Build services for create/register/status transitions.
4. Add REST layer and standardized exception responses.
5. Run tests and stabilize edge-case handling.

**Acceptance Criteria:**

- [ ] Tournament creation and team registration work with max-team validation.
- [ ] Status values are constrained to `OPEN`, `IN_PROGRESS`, `FINISHED`.
- [ ] Domain exceptions map to consistent error payloads.
- [ ] All phase tests pass.

---

### Phase 4: Bracket Generation, Match Scheduling, and Match Completion

**Objective:** Add knockout bracket creation, per-round match scheduling, and tournament auto-close on final completion.

**Files to Modify/Create:**

- `tournament-service/src/main/java/.../bracket/BracketService.java`.
- `tournament-service/src/main/java/.../match/MatchService.java`.
- `tournament-service/src/main/java/.../tournament/TournamentLifecycleService.java`.
- `tournament-service/src/main/java/.../controller/BracketController.java`.

**Tests to Write:**

- `BracketServiceTest`: validates minimum-team constraints and bracket shape.
- `MatchServiceTest`: finish-match sets winner and round progression correctly.
- `TournamentClosureTest`: final match completion transitions tournament to `FINISHED`.

**Steps:**

1. Write failing tests for bracket algorithm and closure behavior.
2. Implement deterministic knockout generator and match scheduling.
3. Implement match completion logic with winner propagation.
4. Trigger auto-closure after final and persist final tournament state.
5. Re-run tests and refactor algorithm edge cases.

**Acceptance Criteria:**

- [ ] Bracket generation enforces minimum teams and valid round structure.
- [ ] Match completion persists scores and winner reliably.
- [ ] Tournament closes automatically once final match is complete.
- [ ] All phase tests pass.

---

### Phase 5: Reward & Wallet Service Domain with Atomic Payouts

**Objective:** Implement wallet management, transaction ledger, rewards, and idempotent/atomic prize distribution.

**Files to Modify/Create:**

- `reward-service/src/main/java/.../wallet/entity/Wallet.java`.
- `reward-service/src/main/java/.../transaction/entity/Transaction.java`.
- `reward-service/src/main/java/.../reward/entity/Reward.java`.
- `reward-service/src/main/java/.../reward/entity/RewardDistribution.java`.
- Repositories, DTOs, services, controllers.
- `reward-service/src/main/resources/db/migration/V1__reward_schema.sql`.
- `reward-service/src/main/java/.../exception/{WalletException,GlobalExceptionHandler}.java`.

**Tests to Write:**

- `WalletServiceTest`: create wallet and balance mutation rules.
- `RewardDistributionServiceTest`: prevents duplicate payouts.
- `RewardTransactionAtomicityIT`: rollback on partial payout failure.

**Steps:**

1. Write failing tests for wallet lifecycle and reward payout invariants.
2. Implement required entities and DB migrations.
3. Implement transactional payout workflow with idempotency guard.
4. Record all credit/debit operations in transaction table.
5. Run tests and validate rollback semantics.

**Acceptance Criteria:**

- [ ] Required 4+ tables exist with correct relationships within service DB.
- [ ] Wallets can be created and queried.
- [ ] Reward distribution creates consistent wallet transactions.
- [ ] Duplicate distribution attempts are blocked.

---

### Phase 6: Inter-Service Communication with OpenFeign

**Objective:** Connect services through Feign flows for stats updates and prize distribution triggers.

**Files to Modify/Create:**

- `tournament-service/src/main/java/.../client/PlayerServiceClient.java`.
- `tournament-service/src/main/java/.../client/RewardServiceClient.java`.
- `reward-service/src/main/java/.../client/TournamentServiceClient.java`.
- `*/src/main/java/.../config/FeignConfig.java`.
- Optional fallback classes for resilient responses.

**Tests to Write:**

- `TournamentToPlayerFeignIT`: finish-match triggers stats update request.
- `TournamentToRewardFeignIT`: final completion triggers `distributePrize`.
- `RewardToTournamentFeignIT`: reward service validates winner via tournament service.
- `FeignFallbackTest`: verifies fallback behavior under downstream failure.

**Steps:**

1. Write failing contract/integration tests for three required Feign flows.
2. Define Feign clients and shared DTO contracts.
3. Integrate client calls into service workflows.
4. Add timeout/fallback configuration from centralized config.
5. Validate calls with integration tests and error-path assertions.

**Acceptance Criteria:**

- [ ] Match completion invokes Player Service stats update.
- [ ] Tournament completion invokes Reward Service distribution.
- [ ] Reward Service can query tournament winner before payout.
- [ ] Failure paths return controlled errors and do not corrupt data.

---

### Phase 7: API Gateway Security (JWT + Role-Based Authorization)

**Objective:** Secure platform entrypoint with custom JWT filter, role policies, and global exception handling.

**Files to Modify/Create:**

- `api-gateway/src/main/java/.../security/JwtUtil.java`.
- `api-gateway/src/main/java/.../security/JwtAuthenticationFilter.java`.
- `api-gateway/src/main/java/.../security/SecurityConfig.java`.
- `api-gateway/src/main/java/.../exception/GlobalExceptionHandler.java`.
- `api-gateway/src/main/resources/application.yml` route + predicate config.

**Tests to Write:**

- `JwtFilterTest`: token extraction and validation scenarios.
- `GatewayAuthorizationTest`: ADMIN-only tournament creation path.
- `GatewayRouteTest`: route forwarding by service ID.
- `GatewayExceptionHandlerTest`: standardized security error payloads.

**Steps:**

1. Write failing tests for JWT auth and role access rules.
2. Implement JWT utility + custom filter.
3. Implement route security policies (`ADMIN` vs `PLAYER`).
4. Add centralized exception mapping for auth failures.
5. Re-run tests and confirm all protected routes behave correctly.

**Acceptance Criteria:**

- [ ] JWT-based authentication works at gateway level.
- [ ] `ADMIN` restriction is enforced for tournament creation/bracket generation.
- [ ] `PLAYER` flows are permitted where expected.
- [ ] Unauthorized/forbidden responses are consistent.

---

### Phase 8: Config Server, Eureka Registration, and Docker Compose

**Objective:** Externalize runtime config, ensure service discovery registration, and make the full stack reproducible via Docker.

**Files to Modify/Create:**

- `config-repo/application.yml` and service-specific `*-service.yml` files.
- `docker-compose.yml`.
- `*/Dockerfile` for all six service containers.
- `.env.example` for environment variable documentation.

**Tests to Write:**

- `ConfigLoadingIT` (per service): verifies remote config consumption.
- `DiscoveryRegistrationIT`: verifies Eureka client registration metadata.
- `DockerComposeSmokeChecklist.md` (manual validation script/checklist).

**Steps:**

1. Write failing integration checks for config and discovery assumptions.
2. Configure Config Server for local/remote git-backed config repo.
3. Add service-specific config files (DB, JWT secret, feign timeout, logging).
4. Build Dockerfiles and compose stack with 3 DB containers + all services.
5. Execute smoke validations for startup order, health, and connectivity.

**Acceptance Criteria:**

- [ ] All services register in Eureka.
- [ ] Config values are sourced from Config Server.
- [ ] Docker compose can start infra + services as one stack.
- [ ] Environment variables are documented and minimal.

---

### Phase 9: End-to-End Validation, Postman Scenarios, and Hardening

**Objective:** Validate the complete business flow and finalize robustness (validation, exceptions, observability).

**Files to Modify/Create:**

- `postman/GameHub.postman_collection.json`.
- `postman/GameHub.postman_environment.json`.
- `docs/test-scenarios.md`.
- Service-level validation/error DTO classes where missing.

**Tests to Write:**

- End-to-end scenario scripts covering:
  1. player registration,
  2. team creation,
  3. tournament creation,
  4. team applications,
  5. bracket generation,
  6. match completion,
  7. reward distribution,
  8. wallet verification.
- Negative-path tests for invalid DTOs and domain exceptions.

**Steps:**

1. Create failing API collection assertions for the required 8-step scenario.
2. Implement missing validation/error handling contracts in services.
3. Add/adjust fallback logic and error payload consistency.
4. Re-run full scenario and negative tests.
5. Freeze API examples and documentation for submission/demo.

**Acceptance Criteria:**

- [ ] Full 8-step scenario passes through gateway.
- [ ] Custom exceptions are exposed consistently across services.
- [ ] DTO validation failures return predictable error format.
- [ ] Postman collection is runnable end-to-end without manual patching.

## Open Questions

1. Which database engine is final (`MySQL` or `PostgreSQL`)?
   - **Option A:** MySQL for easier familiarity and broad examples.
   - **Option B:** PostgreSQL for stronger transactional and JSON capabilities.
   - **Recommendation:** PostgreSQL if team has no constraints; otherwise MySQL to reduce setup friction.

2. How should player authentication credentials be managed initially?
   - **Option A:** Dedicated auth endpoint inside Player Service with BCrypt hashes.
   - **Option B:** Separate auth microservice (more scalable but larger scope).
   - **Recommendation:** Option A for scope control and timeline predictability.

3. Should Feign fallback return cached/default behavior or hard-fail?
   - **Option A:** Soft fallback for read paths, strict fail for write-critical operations.
   - **Option B:** Hard-fail all downstream outages for strict consistency.
   - **Recommendation:** Option A hybrid strategy to preserve UX while protecting data integrity.

4. How many winners share tournament prize?
   - **Option A:** Winner team only (100%).
   - **Option B:** Tiered payout (1st/2nd/3rd).
   - **Recommendation:** Start with Option A; design schema extensible for tiered expansion.

## Risks & Mitigation

- **Risk:** Distributed transaction inconsistency during payout + remote verification.
  - **Mitigation:** Verify winner before payout, enforce idempotency keys, keep payout local transaction atomic.

- **Risk:** Bracket algorithm edge cases (odd team counts, byes).
  - **Mitigation:** Deterministic bracket rules + explicit unit tests for each edge case.

- **Risk:** Gateway security misconfiguration exposing sensitive endpoints.
  - **Mitigation:** Deny-by-default rules, route-specific access tests, token validation tests.

- **Risk:** Environment drift between local runs and containerized runs.
  - **Mitigation:** Centralize config via Config Server + `.env.example` and smoke checklist.

- **Risk:** Feign timeout/failure causing cascading outages.
  - **Mitigation:** Conservative timeouts, fallback strategies for safe reads, retries only where idempotent.

## Success Criteria

- [ ] Three domain microservices implemented with 3+ tables each and separate databases.
- [ ] Inter-service communication uses OpenFeign for all cross-service workflows.
- [ ] API Gateway enforces JWT authentication and role-based authorization.
- [ ] Naming Server (Eureka) and Config Server are fully integrated.
- [ ] Docker Compose starts full platform including infra and databases.
- [ ] Required business flows and Postman scenario complete successfully.
- [ ] All phase-level and integration tests pass in CI/local environment.

## Notes for Atlas

Prioritize strict incremental execution phase-by-phase and do not skip tests. Keep entity/DTO naming consistent across services to reduce integration friction, but avoid sharing domain entities across modules. Prefer Testcontainers for integration checks touching DB or Feign workflows. Implement payout idempotency early in Reward Service to avoid rework in later phases. If timeline is tight, defer non-essential enhancements (tiered payouts, advanced ranking models) until after the mandatory acceptance flow is green.
