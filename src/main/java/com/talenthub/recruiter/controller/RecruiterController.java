package com.talenthub.recruiter.controller;

import com.talenthub.recruiter.dto.RecruiterCreateRequest;
import com.talenthub.recruiter.dto.RecruiterResponse;
import com.talenthub.recruiter.dto.RecruiterUpdateRequest;
import com.talenthub.recruiter.service.RecruiterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/recruiters")
public class RecruiterController {

    private final RecruiterService recruiterService;

    public RecruiterController(RecruiterService recruiterService) {
        this.recruiterService = recruiterService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecruiterResponse createRecruiter(
            @Valid @RequestBody RecruiterCreateRequest request
    ) {
        return RecruiterResponse.from(
                recruiterService.createRecruiter(request)
        );
    }

    @GetMapping
    public List<RecruiterResponse> getAllRecruiters() {
        return recruiterService.getAllRecruiters()
                .stream()
                .map(RecruiterResponse::from)
                .toList();
    }

    @GetMapping("/me")
    public RecruiterResponse getMyRecruiterProfile() {
        return RecruiterResponse.from(
                recruiterService.getMyRecruiterProfile()
        );
    }

    @GetMapping("/count")
    public long countRecruiters() {
        return recruiterService.countRecruiters();
    }

    @GetMapping("/{recruiterId}")
    public RecruiterResponse getRecruiter(
            @PathVariable UUID recruiterId
    ) {
        return RecruiterResponse.from(
                recruiterService.getRecruiter(recruiterId)
        );
    }

    @PatchMapping("/{recruiterId}")
    public RecruiterResponse updateRecruiter(
            @PathVariable UUID recruiterId,
            @Valid @RequestBody RecruiterUpdateRequest request
    ) {
        return RecruiterResponse.from(
                recruiterService.updateRecruiter(recruiterId, request)
        );
    }
}