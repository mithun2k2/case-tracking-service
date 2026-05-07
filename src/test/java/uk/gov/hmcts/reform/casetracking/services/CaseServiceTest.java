package uk.gov.hmcts.reform.casetracking.services;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.casetracking.dto.CreateCaseRequest;
import uk.gov.hmcts.reform.casetracking.dto.UpdateCaseRequest;
import uk.gov.hmcts.reform.casetracking.exceptions.CaseNotFoundException;
import uk.gov.hmcts.reform.casetracking.models.Case;
import uk.gov.hmcts.reform.casetracking.models.CaseStatus;
import uk.gov.hmcts.reform.casetracking.models.CaseType;
import uk.gov.hmcts.reform.casetracking.repositories.CaseRepository;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaseServiceTest {

    @Mock
    private CaseRepository caseRepository;

    private CaseService caseService;

    @BeforeEach
    void setUp() {
        // Use SimpleMeterRegistry so tests don't need a full Spring context
        caseService = new CaseService(caseRepository, new SimpleMeterRegistry());
    }

    @Nested
    @DisplayName("createCase")
    class CreateCase {

        @Test
        @DisplayName("creates and saves a case with SUBMITTED status")
        void shouldCreateCaseWithSubmittedStatus() {
            var request = new CreateCaseRequest(
                "Smith v Jones", "John Smith", CaseType.CIVIL);

            var savedCase = new Case("Smith v Jones", "John Smith", CaseType.CIVIL);
            when(caseRepository.existsByCaseReference(any())).thenReturn(false);
            when(caseRepository.save(any(Case.class))).thenReturn(savedCase);

            Case result = caseService.createCase(request);

            assertThat(result.getStatus()).isEqualTo(CaseStatus.SUBMITTED);
            assertThat(result.getApplicantName()).isEqualTo("John Smith");
            verify(caseRepository).save(any(Case.class));
        }
    }

    @Nested
    @DisplayName("getCase")
    class GetCase {

        @Test
        @DisplayName("returns case when found")
        void shouldReturnCaseWhenFound() {
            UUID id = UUID.randomUUID();
            Case existing = new Case("Test Case", "Jane Doe", CaseType.FAMILY);
            when(caseRepository.findById(id)).thenReturn(Optional.of(existing));

            Case result = caseService.getCase(id);

            assertThat(result.getTitle()).isEqualTo("Test Case");
        }

        @Test
        @DisplayName("throws CaseNotFoundException when not found")
        void shouldThrowWhenNotFound() {
            UUID id = UUID.randomUUID();
            when(caseRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> caseService.getCase(id))
                .isInstanceOf(CaseNotFoundException.class)
                .hasMessageContaining(id.toString());
        }
    }

    @Nested
    @DisplayName("updateCase")
    class UpdateCase {

        @Test
        @DisplayName("updates status and judge when provided")
        void shouldUpdateStatusAndJudge() {
            UUID id = UUID.randomUUID();
            Case existing = new Case("Test Case", "Jane Doe", CaseType.CIVIL);
            when(caseRepository.findById(id)).thenReturn(Optional.of(existing));
            when(caseRepository.save(any(Case.class))).thenReturn(existing);

            var request = new UpdateCaseRequest(CaseStatus.HEARING_SCHEDULED);
            request.setAssignedJudge("Judge Williams");

            Case result = caseService.updateCase(id, request);

            assertThat(result.getStatus()).isEqualTo(CaseStatus.HEARING_SCHEDULED);
            assertThat(result.getAssignedJudge()).isEqualTo("Judge Williams");
        }

        @Test
        @DisplayName("throws when case does not exist")
        void shouldThrowWhenUpdatingNonExistentCase() {
            UUID id = UUID.randomUUID();
            when(caseRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                caseService.updateCase(id, new UpdateCaseRequest(CaseStatus.CLOSED)))
                .isInstanceOf(CaseNotFoundException.class);
        }
    }
}
