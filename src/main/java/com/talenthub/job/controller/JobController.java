
package com.talenthub.job.controller;

import com.talenthub.job.dto.JobCreateRequest;
import com.talenthub.job.dto.JobResponse;
import com.talenthub.job.dto.JobUpdateRequest;
import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;
import com.talenthub.job.service.JobService;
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
@RequestMapping("/api/v1/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    // CREATE

    @PostMapping
    public ResponseEntity<JobResponse> createJob(
            @Valid @RequestBody JobCreateRequest request
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Job job = jobService.createJob(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(JobResponse.from(job, tenantId));
    }

    // UPDATE

    @PatchMapping("/{jobId}")
    public ResponseEntity<JobResponse> updateJob(
            @PathVariable UUID jobId,
            @Valid @RequestBody JobUpdateRequest request
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Job job = jobService.updateJob(jobId, request);

        return ResponseEntity.ok(JobResponse.from(job, tenantId));
    }

    // GET BY ID

    @GetMapping("/{jobId}")
    public ResponseEntity<JobResponse> getJob(
            @PathVariable UUID jobId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Job job = jobService.getJob(jobId, tenantId);

        return ResponseEntity.ok(JobResponse.from(job, tenantId));
    }

    // GET ALL

    @GetMapping
    public ResponseEntity<Page<JobResponse>> getAllJobs(
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<JobResponse> response = jobService
                .getAllJobs(tenantId, pageable)
                .map(job -> JobResponse.from(job, tenantId));

        return ResponseEntity.ok(response);
    }

    // GET BY STATUS

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<JobResponse>> getJobsByStatus(
            @PathVariable JobStatus status,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<JobResponse> response = jobService
                .getJobsByStatus(tenantId, status, pageable)
                .map(job -> JobResponse.from(job, tenantId));

        return ResponseEntity.ok(response);
    }

    // SEARCH

    @GetMapping("/search")
    public ResponseEntity<Page<JobResponse>> searchJobs(
            @RequestParam String keyword,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Page<JobResponse> response = jobService
                .searchJobs(tenantId, keyword, pageable)
                .map(job -> JobResponse.from(job, tenantId));

        return ResponseEntity.ok(response);
    }

    // COUNTS

    @GetMapping("/count")
    public ResponseEntity<Long> countJobs() {
        UUID tenantId = TenantContext.requireTenantId();

        return ResponseEntity.ok(jobService.countJobs(tenantId));
    }

    @GetMapping("/count/status/{status}")
    public ResponseEntity<Long> countJobsByStatus(
            @PathVariable JobStatus status
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        return ResponseEntity.ok(
                jobService.countJobsByStatus(tenantId, status)
        );
    }

    // LIFECYCLE

    @PatchMapping("/{jobId}/publish")
    public ResponseEntity<JobResponse> publishJob(
            @PathVariable UUID jobId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Job job = jobService.publishJob(jobId);

        return ResponseEntity.ok(JobResponse.from(job, tenantId));
    }

    @PatchMapping("/{jobId}/hold")
    public ResponseEntity<JobResponse> putJobOnHold(
            @PathVariable UUID jobId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Job job = jobService.putJobOnHold(jobId);

        return ResponseEntity.ok(JobResponse.from(job, tenantId));
    }

    @PatchMapping("/{jobId}/close")
    public ResponseEntity<JobResponse> closeJob(
            @PathVariable UUID jobId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Job job = jobService.closeJob(jobId);

        return ResponseEntity.ok(JobResponse.from(job, tenantId));
    }

    @PatchMapping("/{jobId}/cancel")
    public ResponseEntity<JobResponse> cancelJob(
            @PathVariable UUID jobId
    ) {
        UUID tenantId = TenantContext.requireTenantId();

        Job job = jobService.cancelJob(jobId);

        return ResponseEntity.ok(JobResponse.from(job, tenantId));
    }
}
