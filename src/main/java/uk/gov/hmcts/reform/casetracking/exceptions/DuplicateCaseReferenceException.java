package uk.gov.hmcts.reform.casetracking.exceptions;

public class DuplicateCaseReferenceException extends RuntimeException {
    public DuplicateCaseReferenceException(String message) {
        super(message);
    }
}
