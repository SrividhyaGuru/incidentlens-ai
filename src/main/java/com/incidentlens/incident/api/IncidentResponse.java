package com.incidentlens.incident.api;

import com.incidentlens.incident.domain.IncidentStatus;
import com.incidentlens.incident.domain.Severity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IncidentResponse(
        UUID id,
        IncidentStatus status,
        Severity severity,
        Instant createdAt,
        Instant updatedAt,
        List<AlertResponse> alerts
) {
}
