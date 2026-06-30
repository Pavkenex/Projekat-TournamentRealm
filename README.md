# GameHub Microservices Platform

A distributed gaming tournament platform built with Spring Boot and Spring Cloud microservices architecture.

## Architecture Overview

This platform consists of six microservices:

### Infrastructure Services

- **naming-server** (port 8761): Eureka service registry for service discovery
- **config-server** (port 8888): Centralized configuration management
- **api-gateway** (port 8080): API Gateway with routing and load balancing

### Business Services

- **player-service** (port 8081): Manages players, teams, and statistics
- **tournament-service** (port 8082): Handles tournaments, matches, and brackets
- **reward-service** (port 8083): Manages wallets and reward distribution

## Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **IDE** (IntelliJ IDEA, Eclipse, or VS Code with Java extensions)

## Project Structure

```
gamehub-platform/
├── naming-server/          # Eureka Server
├── config-server/          # Config Server
├── api-gateway/            # Spring Cloud Gateway
├── player-service/         # Player domain service
├── tournament-service/     # Tournament domain service
├── reward-service/         # Reward domain service
└── pom.xml                 # Root aggregator POM
```

## Getting Started

### Build All Modules

From the root directory:

```bash
mvn clean install
```

### Setup Databases (Docker, Windows PowerShell)

This project uses three MySQL database containers:

- `mysql-player` (`player_db`, host port `3307`)
- `mysql-tournament` (`tournament_db`, host port `3308`)
- `mysql-reward` (`reward_db`, host port `3309`)

From project root:

```powershell
./scripts/setup-databases.ps1
```

Optional flags:

- Start all microservices after DB setup:

   ```powershell
   ./scripts/setup-databases.ps1 -StartAllServices
   ```

- Customize health-check timeout (seconds):

   ```powershell
   ./scripts/setup-databases.ps1 -TimeoutSeconds 300
   ```

- Apply seed data (idempotent):

   ```powershell
   ./scripts/setup-databases.ps1 -SeedData
   ```

Recommended for first run (so Flyway creates schema first):

```powershell
./scripts/setup-databases.ps1 -StartAllServices -SeedData
```

Seed files:

- `scripts/seed/player-seed.sql`
- `scripts/seed/tournament-seed.sql`
- `scripts/seed/reward-seed.sql`

### Run Services

Services should be started in the following order:

1. **Naming Server** (Eureka)

   ```bash
   cd naming-server
   mvn spring-boot:run
   ```

   Verify: http://localhost:8761

2. **Config Server**

   ```bash
   cd config-server
   mvn spring-boot:run
   ```

   Verify: http://localhost:8888/actuator/health

3. **API Gateway**
   ```bash
   cd api-gateway
   mvn spring-boot:run
   ```
4. **Business Services** (can be started in parallel)
   ```bash
   cd player-service && mvn spring-boot:run
   cd tournament-service && mvn spring-boot:run
   cd reward-service && mvn spring-boot:run
   ```

### Verify Deployment

- Eureka Dashboard: http://localhost:8761
- All services should register with Eureka within 30-60 seconds

## Running Tests

### Run all tests from root:

```bash
mvn test
```

### Run tests for a specific module:

```bash
cd <module-name>
mvn test
```

## Technology Stack

- **Spring Boot** 3.2.0
- **Spring Cloud** 2023.0.0
- **Java** 17
- **Maven**

## Development Status

- ✅ Phase 1: Multi-module skeleton and infrastructure foundations
- ⬜ Phase 2: Player service domain implementation
- ⬜ Phase 3: Tournament service domain implementation
- ⬜ Phase 4: Bracket generation and match orchestration
- ⬜ Phase 5: Reward distribution and wallet management
- ⬜ Phase 6: Inter-service communication with Feign
- ⬜ Phase 7: Security and JWT authentication
- ⬜ Phase 8: Database integration and migrations
- ⬜ Phase 9: Containerization with Docker
- ⬜ Phase 10: End-to-end testing

## License

Proprietary - Educational Project
