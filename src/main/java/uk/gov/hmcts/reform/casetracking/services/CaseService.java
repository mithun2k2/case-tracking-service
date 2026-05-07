package uk.gov.hmcts.reform.casetracking.services;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.reform.casetracking.dto.CreateCaseRequest;
import uk.gov.hmcts.reform.casetracking.dto.UpdateCaseRequest;
import uk.gov.hmcts.reform.casetracking.exceptions.CaseNotFoundException;
import uk.gov.hmcts.reform.casetracking.exceptions.DuplicateCaseReferenceException;
import uk.gov.hmcts.reform.casetracking.models.Case;
import uk.gov.hmcts.reform.casetracking.models.CaseStatus;
import uk.gov.hmcts.reform.casetracking.models.CaseType;
import uk.gov.hmcts.reform.casetracking.repositories.CaseRepository;

import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

@Service
@Transactional(readOnly = true)
public class CaseService {

    private final CaseRepository caseRepository;
    private final Counter casesCreatedCounter;
    private final Counter casesUpdatedCounter;
    private final AtomicLong activeCasesGauge;

    public CaseService(CaseRepository caseRepository, MeterRegistry meterRegistry) {
        this.caseRepository = caseRepository;
        // Micrometer counters — scraped by Dynatrace via /metrics endpoint
        this.casesCreatedCounter = Counter.builder("cases.created")
            .description("Total number of cases created")
            .register(meterRegistry);
        this.casesUpdatedCounter = Counter.builder("cases.updated")
            .description("Total number of case status updates")
            .register(meterRegistry);
        this.activeCasesGauge = new AtomicLong(0);
        meterRegistry.gauge("cases.active", activeCasesGauge);
    }

    @Transactional
    public Case createCase(CreateCaseRequest request) {
        Case newCase = new Case(
            request.getTitle(),
            request.getApplicantName(),
            request.getCaseType()
        );

        // Generate unique reference: CT-2024-000001 format
        newCase.setCaseReference(generateCaseReference(newCase.getCaseType()));
        Case saved = caseRepository.save(newCase);

        casesCreatedCounter.increment();
        activeCasesGauge.incrementAndGet();
        return saved;
    }

    // Cached in Redis — busted on update or delete
    @Cacheable(value = "cases", key = "#id")
    public Case getCase(UUID id) {
        return caseRepository.findById(id)
            .orElseThrow(() -> new CaseNotFoundException("Case not found: " + id));
    }

    @Cacheable(value = "cases", key = "'ref-' + #caseReference")
    public Case getCaseByReference(String caseReference) {
        return caseRepository.findByCaseReference(caseReference)
            .orElseThrow(() -> new CaseNotFoundException(
                "Case not found with reference: " + caseReference));
    }

    public Page<Case> getCasesByStatus(CaseStatus status, Pageable pageable) {
        return caseRepository.findByStatus(status, pageable);
    }

    public Page<Case> getCasesByType(CaseType caseType, Pageable pageable) {
        return caseRepository.findByCaseType(caseType, pageable);
    }

    @Transactional
    @CacheEvict(value = "cases", key = "#id")  // evict cached entry on update
    public Case updateCase(UUID id, UpdateCaseRequest request) {
        Case existing = caseRepository.findById(id)
            .orElseThrow(() -> new CaseNotFoundException("Case not found: " + id));

        existing.setStatus(request.getStatus());

        if (request.getAssignedJudge() != null) {
            existing.setAssignedJudge(request.getAssignedJudge());
        }
        if (request.getHearingDate() != null) {
            existing.setHearingDate(request.getHearingDate());
        }

        Case updated = caseRepository.save(existing);
        casesUpdatedCounter.increment();

        if (request.getStatus() == CaseStatus.CLOSED
                || request.getStatus() == CaseStatus.WITHDRAWN) {
            activeCasesGauge.decrementAndGet();
        }

        return updated;
    }

    @Transactional
    @CacheEvict(value = "cases", key = "#id")
    public void deleteCase(UUID id) {
        if (!caseRepository.existsById(id)) {
            throw new CaseNotFoundException("Case not found: " + id);
        }
        caseRepository.deleteById(id);
        activeCasesGauge.decrementAndGet();
    }

    private String generateCaseReference(CaseType caseType) {
        String prefix = caseType.name().substring(0, 2).toUpperCase();
        String year = String.valueOf(LocalDateTime.now().getYear());
        String unique = String.format("%06d", (int)(Math.random() * 999999));
        String ref = prefix + "-" + year + "-" + unique;

        // Ensure uniqueness — retry if collision (extremely rare)
        int attempts = 0;
        while (caseRepository.existsByCaseReference(ref) && attempts < 5) {
            unique = String.format("%06d", (int)(Math.random() * 999999));
            ref = prefix + "-" + year + "-" + unique;
            attempts++;
        }
        if (attempts >= 5) {
            throw new DuplicateCaseReferenceException(
                "Could not generate unique case reference after 5 attempts");
        }
        return ref;
    }
}
