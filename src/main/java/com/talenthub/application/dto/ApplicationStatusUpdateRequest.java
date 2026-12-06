
package com.talenthub.application.dto;

import com.talenthub.application.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ApplicationStatusUpdateRequest(

        @NotNull(message = "Application status is required")
        ApplicationStatus status

) {
}
