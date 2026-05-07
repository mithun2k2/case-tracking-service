package uk.gov.hmcts.reform.casetracking.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "cases")
public class Case {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "case_reference", unique = true, nullable = false, length = 20)
    private String caseReference;

    @Column(nullable = false)
    private String title;

    @Column(name = "applicant_name", nullable = false)
    private String applicantName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "case_type", nullable = false)
    private CaseType caseType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "assigned_judge")
    private String assignedJudge;

    @Column(name = "hearing_date")
    private LocalDateTime hearingDate;

    // Optimistic locking — prevents concurrent update conflicts in K8s multi-pod env
    @Version
    private Long version;

    // JPA requires no-arg constructor
    protected Case() {}

    public Case(String title, String applicantName, CaseType caseType) {
        this.title = title;
        this.applicantName = applicantName;
        this.caseType = caseType;
        this.status = CaseStatus.SUBMITTED;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters
    public UUID getId() { return id; }
    public String getCaseReference() { return caseReference; }
    public String getTitle() { return title; }
    public String getApplicantName() { return applicantName; }
    public CaseStatus getStatus() { return status; }
    public CaseType getCaseType() { return caseType; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getAssignedJudge() { return assignedJudge; }
    public LocalDateTime getHearingDate() { return hearingDate; }
    public Long getVersion() { return version; }

    // Setters for mutable fields only
    public void setCaseReference(String caseReference) { this.caseReference = caseReference; }
    public void setStatus(CaseStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }
    public void setAssignedJudge(String assignedJudge) {
        this.assignedJudge = assignedJudge;
        this.updatedAt = LocalDateTime.now();
    }
    public void setHearingDate(LocalDateTime hearingDate) {
        this.hearingDate = hearingDate;
        this.updatedAt = LocalDateTime.now();
    }
}
