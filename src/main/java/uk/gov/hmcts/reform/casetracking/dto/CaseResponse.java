package uk.gov.hmcts.reform.casetracking.dto;

import uk.gov.hmcts.reform.casetracking.models.Case;
import uk.gov.hmcts.reform.casetracking.models.CaseStatus;
import uk.gov.hmcts.reform.casetracking.models.CaseType;
import java.time.LocalDateTime;
import java.util.UUID;

public class CaseResponse {

    private UUID id;
    private String caseReference;
    private String title;
    private String applicantName;
    private CaseStatus status;
    private CaseType caseType;
    private String assignedJudge;
    private LocalDateTime hearingDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Static factory — keeps controller/service clean
    public static CaseResponse from(Case c) {
        CaseResponse r = new CaseResponse();
        r.id = c.getId();
        r.caseReference = c.getCaseReference();
        r.title = c.getTitle();
        r.applicantName = c.getApplicantName();
        r.status = c.getStatus();
        r.caseType = c.getCaseType();
        r.assignedJudge = c.getAssignedJudge();
        r.hearingDate = c.getHearingDate();
        r.createdAt = c.getCreatedAt();
        r.updatedAt = c.getUpdatedAt();
        return r;
    }

    public UUID getId() { return id; }
    public String getCaseReference() { return caseReference; }
    public String getTitle() { return title; }
    public String getApplicantName() { return applicantName; }
    public CaseStatus getStatus() { return status; }
    public CaseType getCaseType() { return caseType; }
    public String getAssignedJudge() { return assignedJudge; }
    public LocalDateTime getHearingDate() { return hearingDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
