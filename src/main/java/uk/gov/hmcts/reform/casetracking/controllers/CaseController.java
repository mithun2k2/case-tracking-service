package uk.gov.hmcts.reform.casetracking.controllers;

import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import uk.gov.hmcts.reform.casetracking.dto.CaseResponse;
import uk.gov.hmcts.reform.casetracking.dto.CreateCaseRequest;
import uk.gov.hmcts.reform.casetracking.dto.UpdateCaseRequest;
import uk.gov.hmcts.reform.casetracking.models.CaseStatus;
import uk.gov.hmcts.reform.casetracking.models.CaseType;
import uk.gov.hmcts.reform.casetracking.services.CaseService;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/cases")
@Tag(name = "Cases", description = "Case management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @PostMapping
    @Operation(summary = "Submit a new case")
    @ApiResponse(responseCode = "201", description = "Case created")
    @ApiResponse(responseCode = "400", description = "Invalid request body")
    @ApiResponse(responseCode = "401", description = "Unauthorised")
    @Timed(value = "cases.create", description = "Time to create a case")
    public ResponseEntity<CaseResponse> createCase(
            @Valid @RequestBody CreateCaseRequest request) {

        var created = caseService.createCase(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
            .toUri();

        return ResponseEntity.created(location).body(CaseResponse.from(created));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a case by ID")
    @ApiResponse(responseCode = "200", description = "Case found")
    @ApiResponse(responseCode = "404", description = "Case not found")
    @Timed(value = "cases.get", description = "Time to retrieve a case by ID")
    public ResponseEntity<CaseResponse> getCase(
            @Parameter(description = "Case UUID") @PathVariable UUID id) {

        return ResponseEntity.ok(CaseResponse.from(caseService.getCase(id)));
    }

    @GetMapping("/reference/{ref}")
    @Operation(summary = "Get a case by reference (e.g. CI-2024-000123)")
    @Timed(value = "cases.getByRef")
    public ResponseEntity<CaseResponse> getCaseByReference(@PathVariable String ref) {
        return ResponseEntity.ok(CaseResponse.from(caseService.getCaseByReference(ref)));
    }

    @GetMapping
    @Operation(summary = "List cases with optional filters and pagination")
    @Timed(value = "cases.list")
    public ResponseEntity<Page<CaseResponse>> listCases(
            @RequestParam(required = false) CaseStatus status,
            @RequestParam(required = false) CaseType caseType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction) {

        var pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        Page<CaseResponse> results;

        if (status != null && caseType != null) {
            results = caseService.getCasesByStatus(status, pageable)
                .map(CaseResponse::from);
        } else if (status != null) {
            results = caseService.getCasesByStatus(status, pageable).map(CaseResponse::from);
        } else if (caseType != null) {
            results = caseService.getCasesByType(caseType, pageable).map(CaseResponse::from);
        } else {
            results = caseService.getCasesByStatus(null, pageable).map(CaseResponse::from);
        }

        return ResponseEntity.ok(results);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update case status, judge or hearing date")
    @ApiResponse(responseCode = "200", description = "Case updated")
    @ApiResponse(responseCode = "404", description = "Case not found")
    @ApiResponse(responseCode = "409", description = "Concurrent modification conflict")
    @Timed(value = "cases.update")
    public ResponseEntity<CaseResponse> updateCase(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCaseRequest request) {

        return ResponseEntity.ok(CaseResponse.from(caseService.updateCase(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a case (admin only)")
    @ApiResponse(responseCode = "204", description = "Case deleted")
    @Timed(value = "cases.delete")
    public ResponseEntity<Void> deleteCase(@PathVariable UUID id) {
        caseService.deleteCase(id);
        return ResponseEntity.noContent().build();
    }
}
