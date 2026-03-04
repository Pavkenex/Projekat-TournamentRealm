# GameHub Phase 9 Test Scenarios

## Scope
This document defines executable end-to-end and negative-path scenarios through the API Gateway (`http://localhost:8080`) for:
- Player domain
- Tournament domain
- Reward domain
- Security and validation hardening

## Preconditions
- Platform started (`docker compose up -d`) with all six services healthy in Eureka.
- Gateway JWT secret aligned with config (`JWT_SECRET` in `.env` / runtime).
- Postman environment imported from `postman/GameHub.postman_environment.json`.
- Valid tokens set:
  - `adminJwt`: token containing role `ADMIN`
  - `playerJwt`: token containing role `PLAYER`

## Scenario A - Security Negative Paths
1. Call protected endpoint without token (`GET /api/players/1`).
   - Expected: `401 Unauthorized`
   - Expected payload fields: `error`, `message`
2. Call admin-only endpoint with player token (`POST /api/tournaments`).
   - Expected: `403 Forbidden`
   - Expected payload fields: `error`, `message`

## Scenario B - Player Domain Happy Path
1. Register owner player (`POST /api/players/register`).
2. Register member player (`POST /api/players/register`).
3. Get owner player (`GET /api/players/{id}` with `playerJwt`).
4. Create team (`POST /api/teams` with `playerJwt`).
5. Join team (`POST /api/teams/join` with `playerJwt`).

Expected:
- IDs captured in Postman environment (`ownerPlayerId`, `memberPlayerId`, `teamId`).
- All responses in 2xx range.

## Scenario C - Tournament Domain Flow
1. Create tournament with admin token (`POST /api/tournaments`).
2. Register team in tournament (`POST /api/tournaments/{id}/register`).
3. Generate bracket (`POST /api/tournaments/{id}/bracket/generate`).

Expected:
- `tournamentId` captured in environment.
- Bracket generation returns `201` and non-empty `message`.

## Scenario D - Reward Domain Flow + Negative Distribution
1. Create wallet for owner player (`POST /api/wallets`).
2. Initialize reward for tournament (`POST /api/rewards`).
3. Attempt reward distribution before winner resolution (`POST /api/rewards/distribute`).

Expected:
- Wallet and reward initialization succeed (`201`).
- Distribution attempt fails with expected failure status (`400`/`404`/`503` depending on state/downstream).
- Error response includes unified keys: `error` and `message`.

## Scenario E - Validation Hardening
1. Submit invalid player registration payload.

Expected:
- `400 Bad Request`
- Unified validation payload keys: `message`, `error`, `errors`, `fieldErrors`.

## Notes on Unified Error Contract
For cross-service compatibility, business services expose alias keys in error payloads:
- Message aliases: `message` and `error`
- Validation map aliases: `errors` and `fieldErrors`

This allows clients to migrate safely without breaking older integrations.
