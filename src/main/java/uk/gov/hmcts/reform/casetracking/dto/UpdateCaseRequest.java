package uk.gov.hmcts.reform.casetracking.dto;

import jakarta.validation.constraints.NotNull;
import uk.gov.hmcts.reform.casetracking.models.CaseStatus;
import java.time.LocalDateTime;

public class UpdateCaseRequest {

    @NotNull(message = "Status is required")
    private CaseStatus status;

    private String assignedJudge;
    private LocalDateTime hearingDate;

    protected UpdateCaseRequest() {}

    public UpdateCaseRequest(CaseStatus status) { this.status = status; }

    public CaseStatus getStatus() { return status; }
    public String getAssignedJudge() { return assignedJudge; }
    public LocalDateTime getHearingDate() { return hearingDate; }

    public void setAssignedJudge(String assignedJudge) { this.assignedJudge = assignedJudge; }
    public void setHearingDate(LocalDateTime hearingDate) { this.hearingDate = hearingDate; }
}
