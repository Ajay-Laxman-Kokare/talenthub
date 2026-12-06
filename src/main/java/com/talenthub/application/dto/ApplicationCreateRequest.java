package com.talenthub.application.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ApplicationCreateRequest(

        @NotNull(message = "Candidate ID is required")
        UUID candidateId,

        @NotNull(message = "Job ID is required")
        UUID jobId

) {
}