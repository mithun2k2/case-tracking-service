# Case Tracking Service

A production-grade Spring Boot microservice modelled on the [HMCTS spring-boot-template](https://github.com/hmcts/spring-boot-template).

Runs on port **4550** — the HMCTS standard.

## Architecture

```
Azure Front Door (WAF)
  └─ Azure API Management (JWT auth + rate limiting)
       └─ Application Gateway (L7 LB + health probes)
            └─ AKS Pod — this service (port 4550)
                 ├─ PostgreSQL (JPA + Flyway)
                 ├─ Redis (Spring Cache)
                 └─ Micrometer → Dynatrace (/metrics)
```

## Running locally

```bash
docker compose up
```

Service available at: http://localhost:4550  
Swagger UI: http://localhost:4550/swagger-ui.html  
Health: http://localhost:4550/health

## Building

```bash
./gradlew build          # compile + unit tests + checkstyle
./gradlew integration    # integration tests (needs Docker for Testcontainers)
./gradlew jacocoTestReport          # coverage report → build/reports/jacoco/
./gradlew dependencyCheckAnalyze    # OWASP CVE scan
./gradlew dependencyUpdates         # check for outdated dependencies
```

## API

| Method | Path | Description |
|--------|------|-------------|
| POST | /cases | Submit a new case |
| GET | /cases/{id} | Get case by UUID |
| GET | /cases/reference/{ref} | Get case by reference (e.g. CI-2024-000123) |
| GET | /cases?status=SUBMITTED&page=0&size=20 | List cases with filters |
| PATCH | /cases/{id} | Update status / judge / hearing date |
| DELETE | /cases/{id} | Delete (admin role) |

## Project structure

```
src/
├── main/java/uk/gov/hmcts/reform/casetracking/
│   ├── Application.java              — entry point (@SpringBootApplication)
│   ├── controllers/CaseController.java   — @RestController, all endpoints
│   ├── services/CaseService.java         — business logic, Redis caching
│   ├── repositories/CaseRepository.java  — Spring Data JPA
│   ├── models/Case.java                  — @Entity with optimistic locking
│   ├── dto/                              — Request/Response DTOs
│   ├── config/SecurityConfig.java        — OAuth2 resource server
│   └── exceptions/GlobalExceptionHandler.java  — RFC 7807 problem details
├── main/resources/
│   ├── application.yaml              — env var injection, actuator, Redis config
│   └── db/migration/V1__create_cases_table.sql  — Flyway schema
├── test/                             — unit tests (Mockito, no Spring context)
└── integrationTest/                  — Testcontainers (real Postgres + Redis)

infrastructure/main.tf    — Terraform: Azure PostgreSQL, Redis, Key Vault
charts/                   — Helm chart for AKS deployment
.github/workflows/ci.yml  — GitHub Actions CI (mirrors Jenkins pipeline)
Jenkinsfile_template      — HMCTS Jenkins pipeline definition
Dockerfile                — Multi-stage build, non-root user, JVM container tuning
docker-compose.yml        — Local dev: app + postgres + redis
```

## Security

- JWT validation via Spring OAuth2 Resource Server (HMCTS IDAM)
- Role-based access: `caseworker`, `judge`, `admin`
- Health/metrics endpoints always public (required by K8s probes)
- OWASP Dependency Check runs in CI — fails build on CVSS ≥ 8
- Secrets injected from Azure Key Vault via K8s CSI driver (never in Git)
- Optimistic locking on `Case` entity prevents concurrent update races

## Deployment

Deployed to AKS via Helm. Secrets come from Azure Key Vault:

```yaml
# values.yaml (excerpt)
keyVaults:
  "case-tracking":
    secrets:
      - name: postgres-password
        alias: POSTGRES_PASSWORD
```

Jenkins pipeline: build → test → OWASP → Docker push to ACR → `helm upgrade`
