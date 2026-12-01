package com.incidentlens.incident.api;

import com.incidentlens.incident.domain.Severity;

import java.time.Instant;
import java.util.UUID;

public record AlertResponse(
        UUID id,
        String source,
        String service,
        String alertType,
        Severity severity,
        String message,
        Instant occurredAt,
        Instant receivedAt
) {
}
