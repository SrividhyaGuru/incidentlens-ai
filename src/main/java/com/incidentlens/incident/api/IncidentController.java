package com.incidentlens.incident.api;

import com.incidentlens.incident.service.IncidentQueryService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {
    private final IncidentQueryService queryService;

    public IncidentController(IncidentQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<IncidentResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.of(queryService.findById(id));
    }
}
