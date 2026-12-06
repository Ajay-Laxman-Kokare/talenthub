
package com.talenthub.application.controller;

import com.talenthub.application.dto.ApplicationCreateRequest;
import com.talenthub.application.dto.ApplicationResponse;
import com.talenthub.application.dto.ApplicationStatusUpdateRequest;
import com.talenthub.application.entity.Application;
import com.talenthub.application.entity.ApplicationStatus;
import com.talenthub.application.service.ApplicationService;
import com.talenthub.tenant.context.TenantContext;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    // CREATE APPLICATION

    @PostMapping
    public ResponseEntity<ApplicationResponse> createApplication(
            @Valid @RequestBody ApplicationCreateRequest request
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Application application =
                applicationService.createApplication(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApplicationResponse.from(application, tenantId));
    }

    // UPDATE APPLICATION STATUS

    @PatchMapping("/{applicationId}/status")
    public ResponseEntity<ApplicationResponse> updateApplicationStatus(
            @PathVariable UUID applicationId,
            @Valid @RequestBody ApplicationStatusUpdateRequest request
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Application application =
                applicationService.updateApplicationStatus(
                        applicationId, request
                );

        return ResponseEntity.ok(
                ApplicationResponse.from(application, tenantId)
        );
    }

    // GET APPLICATION BY ID

    @GetMapping("/{applicationId}")
    public ResponseEntity<ApplicationResponse> getApplication(
            @PathVariable UUID applicationId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Application application = applicationService.getApplication(
                applicationId, tenantId
        );

        return ResponseEntity.ok(
                ApplicationResponse.from(application, tenantId)
        );
    }

    // GET ALL APPLICATIONS

    @GetMapping
    public ResponseEntity<Page<ApplicationResponse>> getAllApplications(
            @PageableDefault(
                    size = 20,
                    sort = "appliedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<ApplicationResponse> response =
                applicationService.getAllApplications(
                        tenantId, pageable
                ).map(application ->
                        ApplicationResponse.from(application, tenantId)
                );

        return ResponseEntity.ok(response);
    }

    // GET APPLICATIONS BY STATUS

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<ApplicationResponse>> getApplicationsByStatus(
            @PathVariable ApplicationStatus status,
            @PageableDefault(
                    size = 20,
                    sort = "appliedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<ApplicationResponse> response =
                applicationService.getApplicationsByStatus(
                        tenantId, status, pageable
                ).map(application ->
                        ApplicationResponse.from(application, tenantId)
                );

        return ResponseEntity.ok(response);
    }

    // GET APPLICATIONS FOR A JOB

    @GetMapping("/job/{jobId}")
    public ResponseEntity<Page<ApplicationResponse>> getApplicationsForJob(
            @PathVariable UUID jobId,
            @PageableDefault(
                    size = 20,
                    sort = "appliedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<ApplicationResponse> response =
                applicationService.getApplicationsForJob(
                        tenantId, jobId, pageable
                ).map(application ->
                        ApplicationResponse.from(application, tenantId)
                );

        return ResponseEntity.ok(response);
    }

    // GET APPLICATIONS FOR A CANDIDATE

    @GetMapping("/candidate/{candidateId}")
    public ResponseEntity<Page<ApplicationResponse>>
    getApplicationsForCandidate(
            @PathVariable UUID candidateId,
            @PageableDefault(
                    size = 20,
                    sort = "appliedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<ApplicationResponse> response =
                applicationService.getApplicationsForCandidate(
                        tenantId, candidateId, pageable
                ).map(application ->
                        ApplicationResponse.from(application, tenantId)
                );

        return ResponseEntity.ok(response);
    }

    // CHECK WHETHER CANDIDATE HAS APPLIED

    @GetMapping("/exists")
    public ResponseEntity<Boolean> hasCandidateApplied(
            @RequestParam UUID candidateId,
            @RequestParam UUID jobId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        return ResponseEntity.ok(
                applicationService.hasCandidateApplied(
                        tenantId, candidateId, jobId
                )
        );
    }

    // COUNT BY STATUS

    @GetMapping("/count/status/{status}")
    public ResponseEntity<Long> countApplicationsByStatus(
            @PathVariable ApplicationStatus status
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        return ResponseEntity.ok(
                applicationService.countApplicationsByStatus(
                        tenantId, status
                )
        );
    }

    // COUNT FOR A JOB

    @GetMapping("/count/job/{jobId}")
    public ResponseEntity<Long> countApplicationsForJob(
            @PathVariable UUID jobId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        return ResponseEntity.ok(
                applicationService.countApplicationsForJob(
                        tenantId, jobId
                )
        );
    }
}
