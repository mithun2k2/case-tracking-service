package uk.gov.hmcts.reform.casetracking.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uk.gov.hmcts.reform.casetracking.models.Case;
import uk.gov.hmcts.reform.casetracking.models.CaseStatus;
import uk.gov.hmcts.reform.casetracking.models.CaseType;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CaseRepository extends JpaRepository<Case, UUID> {

    Optional<Case> findByCaseReference(String caseReference);

    Page<Case> findByStatus(CaseStatus status, Pageable pageable);

    Page<Case> findByCaseType(CaseType caseType, Pageable pageable);

    // Named query — keeps complex SQL readable and testable
    @Query("SELECT c FROM Case c WHERE c.status = :status AND c.caseType = :type")
    Page<Case> findByStatusAndType(
        @Param("status") CaseStatus status,
        @Param("type") CaseType type,
        Pageable pageable
    );

    boolean existsByCaseReference(String caseReference);
}
