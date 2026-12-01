package com.incidentlens.incident.api;

import com.incidentlens.incident.domain.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record AlertRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = "[a-zA-Z0-9._-]+") String source,
        @NotBlank @Size(max = 100) @Pattern(regexp = "[a-zA-Z0-9._-]+") String service,
        @NotBlank @Size(max = 100) @Pattern(regexp = "[a-zA-Z0-9._-]+") String alertType,
        @NotNull Severity severity,
        @NotBlank String message,
        Instant occurredAt

) {
}
