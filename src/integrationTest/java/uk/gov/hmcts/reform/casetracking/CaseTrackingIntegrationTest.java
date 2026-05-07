package uk.gov.hmcts.reform.casetracking;

import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import uk.gov.hmcts.reform.casetracking.dto.CaseResponse;
import uk.gov.hmcts.reform.casetracking.dto.CreateCaseRequest;
import uk.gov.hmcts.reform.casetracking.models.CaseStatus;
import uk.gov.hmcts.reform.casetracking.models.CaseType;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests — spins up real PostgreSQL and Redis via Testcontainers.
 * This runs in Jenkins as a separate 'integration' task after unit tests.
 * Mirrors how the service runs in AKS (real DB, real Redis, full Spring context).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class CaseTrackingIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
        .withDatabaseName("casetracking_test")
        .withUsername("test")
        .withPassword("test");

    @Container
    static RedisContainer redis = new RedisContainer("redis:7-alpine");

    // Inject real container URLs into Spring properties
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("POSTGRES_HOST", postgres::getHost);
        registry.add("POSTGRES_PORT", postgres::getFirstMappedPort);
        registry.add("POSTGRES_DB", postgres::getDatabaseName);
        registry.add("POSTGRES_USER", postgres::getUsername);
        registry.add("POSTGRES_PASSWORD", postgres::getPassword);
        registry.add("REDIS_HOST", redis::getHost);
        registry.add("REDIS_PORT", redis::getFirstMappedPort);
        registry.add("REDIS_PASSWORD", () -> "");
        registry.add("REDIS_SSL_ENABLED", () -> "false");
        // Disable JWT validation for integration tests
        registry.add("spring.autoconfigure.exclude",
            () -> "org.springframework.boot.autoconfigure.security.oauth2.resource.servlet"
                + ".OAuth2ResourceServerAutoConfiguration");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("POST /cases creates a case and returns 201 with Location header")
    void shouldCreateCase() {
        var request = new CreateCaseRequest(
            "Smith v Jones", "John Smith", CaseType.CIVIL);

        ResponseEntity<CaseResponse> response = restTemplate.postForEntity(
            "/cases", request, CaseResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).isNotNull();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(CaseStatus.SUBMITTED);
        assertThat(response.getBody().getCaseReference()).startsWith("CI-");
    }

    @Test
    @DisplayName("GET /cases/{id} returns 404 for unknown ID")
    void shouldReturn404ForUnknownCase() {
        ResponseEntity<String> response = restTemplate.getForEntity(
            "/cases/00000000-0000-0000-0000-000000000000", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("health endpoint returns UP")
    void shouldReturnHealthUp() {
        ResponseEntity<String> response = restTemplate.getForEntity("/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("UP");
    }
}
