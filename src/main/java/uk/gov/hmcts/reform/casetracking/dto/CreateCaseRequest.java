package uk.gov.hmcts.reform.casetracking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uk.gov.hmcts.reform.casetracking.models.CaseType;

public class CreateCaseRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @NotBlank(message = "Applicant name is required")
    @Size(max = 100, message = "Applicant name must not exceed 100 characters")
    private String applicantName;

    @NotNull(message = "Case type is required")
    private CaseType caseType;

    protected CreateCaseRequest() {}

    public CreateCaseRequest(String title, String applicantName, CaseType caseType) {
        this.title = title;
        this.applicantName = applicantName;
        this.caseType = caseType;
    }

    public String getTitle() { return title; }
    public String getApplicantName() { return applicantName; }
    public CaseType getCaseType() { return caseType; }
}
