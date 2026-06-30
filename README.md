# GameHub Microservices Platform

A distributed gaming tournament platform built with Spring Boot and Spring Cloud.

## Architecture Overview

The platform consists of six services.

### Infrastructure Services

- **naming-server** (port `8761`): Eureka service registry for service discovery
- **config-server** (port `8888`): Centralized configuration server backed by `config-repo/`
- **api-gateway** (port `8080`): Gateway routing, JWT authentication, and role-based authorization

### Business Services

- **player-service** (port `8081`): Players, teams, membership, and statistics
- **tournament-service** (port `8082`): Tournaments, registrations, brackets, and matches
- **reward-service** (port `8083`): Wallets, rewards, and reward distribution

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- Docker and Docker Compose

## Project Structure

```text
gamehub-platform/
├── naming-server/          # Eureka Server
├── config-server/          # Config Server
├── api-gateway/            # Spring Cloud Gateway
├── player-service/         # Player domain service
├── tournament-service/     # Tournament domain service
├── reward-service/         # Reward domain service
├── config-repo/            # Externalized service configuration
├── postman/                # Postman collection and environment
├── scripts/                # Local setup and simulation scripts
├── docker-compose.yml      # Local container orchestration
└── pom.xml                 # Root aggregator POM
```

## Getting Started

### Configure Environment

From the root directory:

```powershell
Copy-Item .env.example .env
```

Update `.env` with local values for JWT and database passwords. The `.env` file is ignored by Git.

### Build All Modules

```bash
mvn clean install
```

### Run With Docker Compose

```bash
docker compose up --build
```

### Setup Databases Only (Windows PowerShell)

This project uses three MySQL database containers:

- `mysql-player` (`player_db`, host port `3307`)
- `mysql-tournament` (`tournament_db`, host port `3308`)
- `mysql-reward` (`reward_db`, host port `3309`)

From the project root:

```powershell
./scripts/setup-databases.ps1
```

Useful flags:

- `-StartAllServices`: start all microservices after database setup
- `-SeedData`: apply idempotent seed data
- `-TimeoutSeconds 300`: customize health-check timeout

Recommended first run:

```powershell
./scripts/setup-databases.ps1 -StartAllServices -SeedData
```

## Running Services Manually

If you are not using Docker Compose, start services in this order after setting the required environment variables.

1. Naming Server

```bash
cd naming-server
mvn spring-boot:run
```

Verify: `http://localhost:8761`

2. Config Server

```bash
cd config-server
mvn spring-boot:run
```

Verify: `http://localhost:8888/actuator/health`

3. API Gateway

```bash
cd api-gateway
mvn spring-boot:run
```

4. Business Services

Start each service from a separate terminal:

```bash
cd player-service
mvn spring-boot:run
```

```bash
cd tournament-service
mvn spring-boot:run
```

```bash
cd reward-service
mvn spring-boot:run
```

## Verification

- Eureka Dashboard: `http://localhost:8761`
- API Gateway: `http://localhost:8080`
- Postman assets: `postman/GameHub.postman_collection.json` and `postman/GameHub.postman_environment.json`

## Running Tests

Run all tests from the root directory:

```bash
mvn test
```

Run tests for a specific module:

```bash
cd <module-name>
mvn test
```

## Technology Stack

- Spring Boot 3.2.0
- Spring Cloud 2023.0.0
- Java 17
- Maven
- Docker Compose
