## Phase 7 Complete: API Gateway Security (JWT + Role-Based Authorization)

Implemented JWT authentication and route-level authorization at the API Gateway with ADMIN restrictions for tournament creation/bracket generation and PLAYER/ADMIN access for gameplay API routes. Added standardized 401/403 JSON responses, explicit gateway service routes, and full test coverage for JWT behavior, authorization policy, route registration, and security payload consistency.

**Files created/changed:**

- `api-gateway/pom.xml`
- `api-gateway/src/main/resources/application.yml`
- `api-gateway/src/main/java/com/gamehub/apigateway/security/JwtUtil.java`
- `api-gateway/src/main/java/com/gamehub/apigateway/security/JwtAuthenticationFilter.java`
- `api-gateway/src/main/java/com/gamehub/apigateway/security/SecurityConfig.java`
- `api-gateway/src/main/java/com/gamehub/apigateway/exception/GlobalExceptionHandler.java`
- `api-gateway/src/test/resources/application-test.yml`
- `api-gateway/src/test/java/com/gamehub/apigateway/ContextLoadsTest.java`
- `api-gateway/src/test/java/com/gamehub/apigateway/security/JwtFilterTest.java`
- `api-gateway/src/test/java/com/gamehub/apigateway/security/GatewayAuthorizationTest.java`
- `api-gateway/src/test/java/com/gamehub/apigateway/security/GatewayRouteTest.java`
- `api-gateway/src/test/java/com/gamehub/apigateway/exception/GatewayExceptionHandlerTest.java`

**Functions created/changed:**

- `JwtUtil.generateToken(...)`
- `JwtUtil.extractUsername(...)`
- `JwtUtil.extractRole(...)`
- `JwtUtil.validateToken(...)`
- `JwtAuthenticationFilter.filter(...)`
- `SecurityConfig.securityWebFilterChain(...)`
- `GlobalExceptionHandler.authenticationEntryPoint()`
- `GlobalExceptionHandler.accessDeniedHandler()`
- `GlobalExceptionHandler.writeUnauthorized(...)`

**Tests created/changed:**

- `JwtFilterTest`
- `GatewayAuthorizationTest`
- `GatewayRouteTest`
- `GatewayExceptionHandlerTest`
- `ContextLoadsTest`

**Review Status:** APPROVED

**Git Commit Message:**
feat: secure api gateway with jwt and role policies

- add jwt utility and authentication filter for gateway requests
- enforce admin-only access for tournament create and bracket generation
- add standardized json responses for unauthorized and forbidden errors
- define explicit gateway routes for player, tournament, and reward services
- add gateway security and routing test suite for jwt, authz, and payloads
