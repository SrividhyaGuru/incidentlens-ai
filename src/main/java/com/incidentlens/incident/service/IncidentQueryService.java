package com.incidentlens.incident.service;

import com.incidentlens.incident.api.AlertResponse;
import com.incidentlens.incident.api.IncidentResponse;
import com.incidentlens.incident.domain.Alert;
import com.incidentlens.incident.domain.Incident;
import com.incidentlens.incident.repository.AlertRepository;
import com.incidentlens.incident.repository.IncidentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class IncidentQueryService {
    private final IncidentRepository incidentRepository;
    private final AlertRepository alertRepository;

    public IncidentQueryService(IncidentRepository incidentRepository, AlertRepository alertRepository) {
        this.incidentRepository = incidentRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public Optional<IncidentResponse> findById(UUID id) {
        return incidentRepository.findById(id).map(this::toResponse);
    }

    private IncidentResponse toResponse(Incident incident) {
        List<AlertResponse> alerts = alertRepository.findByIncident_IdOrderByReceivedAtAscIdAsc(incident.getId())
                .stream()
                .map(this::toResponse)
                .toList();
        return new IncidentResponse(incident.getId(), incident.getStatus(), incident.getSeverity(),
                incident.getCreatedAt(), incident.getUpdatedAt(), alerts);
    }

    private AlertResponse toResponse(Alert alert) {
        return new AlertResponse(alert.getId(), alert.getSource(), alert.getService(), alert.getType(),
                alert.getSeverity(), alert.getMessage(), alert.getOccurredAt(), alert.getReceivedAt());
    }
}
