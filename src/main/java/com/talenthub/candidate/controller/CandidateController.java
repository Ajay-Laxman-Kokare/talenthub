
package com.talenthub.candidate.controller;

import com.talenthub.candidate.dto.CandidateCreateRequest;
import com.talenthub.candidate.dto.CandidateUpdateRequest;
import com.talenthub.candidate.dto.CandidateResponse;
import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;
import com.talenthub.candidate.service.CandidateService;
import com.talenthub.tenant.context.TenantContext;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/candidates")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    // CREATE CANDIDATE

    @PostMapping
    public ResponseEntity<CandidateResponse> createCandidate(
            @Valid @RequestBody CandidateCreateRequest request
    ) {
        Candidate candidate = candidateService.createCandidate(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CandidateResponse.from(candidate));
    }

    // UPDATE CANDIDATE

    @PatchMapping("/{candidateId}")
    public ResponseEntity<CandidateResponse> updateCandidate(
            @PathVariable UUID candidateId,
            @Valid @RequestBody CandidateUpdateRequest request
    ) {
        Candidate candidate = candidateService.updateCandidate(
                candidateId,
                request
        );

        return ResponseEntity.ok(CandidateResponse.from(candidate));
    }

    // GET ALL CANDIDATES

    @GetMapping
    public ResponseEntity<Page<CandidateResponse>> getAllCandidates(
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<CandidateResponse> response =
                candidateService.getAllCandidates(tenantId, pageable)
                        .map(CandidateResponse::from);

        return ResponseEntity.ok(response);
    }

    // GET CANDIDATE BY ID

    @GetMapping("/{candidateId}")
    public ResponseEntity<CandidateResponse> getCandidate(
            @PathVariable UUID candidateId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Candidate candidate =
                candidateService.getCandidate(candidateId, tenantId);

        return ResponseEntity.ok(CandidateResponse.from(candidate));
    }

    // SEARCH CANDIDATES

    @GetMapping("/search")
    public ResponseEntity<Page<CandidateResponse>> searchCandidates(
            @RequestParam String keyword,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<CandidateResponse> response =
                candidateService.searchCandidates(
                        tenantId,
                        keyword,
                        pageable
                ).map(CandidateResponse::from);

        return ResponseEntity.ok(response);
    }

    // FILTER CANDIDATES BY STATUS

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<CandidateResponse>> getCandidatesByStatus(
            @PathVariable CandidateStatus status,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<CandidateResponse> response =
                candidateService.getCandidatesByStatus(
                        tenantId,
                        status,
                        pageable
                ).map(CandidateResponse::from);

        return ResponseEntity.ok(response);
    }

    // COUNT ALL CANDIDATES

    @GetMapping("/count")
    public ResponseEntity<Long> countCandidates() {

        UUID tenantId = TenantContext.requireTenantId();

        return ResponseEntity.ok(
                candidateService.countCandidates(tenantId)
        );
    }

    // COUNT CANDIDATES BY STATUS

    @GetMapping("/count/status/{status}")
    public ResponseEntity<Long> countCandidatesByStatus(
            @PathVariable CandidateStatus status
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        return ResponseEntity.ok(
                candidateService.countCandidatesByStatus(
                        tenantId,
                        status
                )
        );
    }
    // ARCHIVE CANDIDATE

    @PatchMapping("/{candidateId}/archive")
    public ResponseEntity<CandidateResponse> archiveCandidate(
            @PathVariable UUID candidateId
    ) {
        Candidate candidate = candidateService.archiveCandidate(candidateId);

        return ResponseEntity.ok(CandidateResponse.from(candidate));
    }

    // REACTIVATE CANDIDATE

    @PatchMapping("/{candidateId}/reactivate")
    public ResponseEntity<CandidateResponse> reactivateCandidate(
            @PathVariable UUID candidateId
    ) {
        Candidate candidate = candidateService.reactivateCandidate(candidateId);

        return ResponseEntity.ok(CandidateResponse.from(candidate));
    }

    // MULTI-CRITERIA CANDIDATE FILTERING

    @GetMapping("/filter")
    public ResponseEntity<Page<CandidateResponse>> filterCandidates(

            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String location,

            @RequestParam(required = false) BigDecimal minExperience,
            @RequestParam(required = false) BigDecimal maxExperience,

            @RequestParam(required = false) CandidateStatus status,
            @RequestParam(required = false) UUID assignedRecruiterId,

            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {

        UUID tenantId = TenantContext.requireTenantId();

        Page<CandidateResponse> response =
                candidateService.filterCandidates(
                        tenantId,
                        keyword,
                        company,
                        location,
                        minExperience,
                        maxExperience,
                        status,
                        assignedRecruiterId,
                        pageable
                ).map(CandidateResponse::from);

        return ResponseEntity.ok(response);
    }
}
