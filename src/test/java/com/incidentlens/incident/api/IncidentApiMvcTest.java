package com.incidentlens.incident.api;

import com.incidentlens.incident.domain.IncidentStatus;
import com.incidentlens.incident.domain.Severity;
import com.incidentlens.incident.service.AlertIngestionService;
import com.incidentlens.incident.service.IncidentQueryService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("slice")
@WebMvcTest({AlertController.class, IncidentController.class})
class IncidentApiMvcTest {
    private static final String VALID_ALERT = """
            {"source":"Prometheus","service":"Payment.API","alertType":"High_Error-Rate9",
             "severity":"CRITICAL","message":"Échec du paiement 🚨"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AlertIngestionService ingestionService;

    @MockitoBean
    private IncidentQueryService queryService;

    @ParameterizedTest
    @ValueSource(ints = {1, 100})
    void acceptsAsciiIdentifierBoundariesAndPreservesCase(int length) throws Exception {
        UUID id = UUID.randomUUID();
        String source = "Prometheus".repeat(10).substring(0, length);
        String service = "Payment.API".repeat(10).substring(0, length);
        String alertType = "High_Error-Rate9".repeat(10).substring(0, length);
        AlertRequest request = new AlertRequest(source, service, alertType, Severity.CRITICAL,
                "Échec du paiement 🚨", null);
        when(ingestionService.ingest(request)).thenReturn(id);

        mvc.perform(post("/api/v1/alerts").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(VALID_ALERT.replace("Prometheus", source)
                                .replace("Payment.API", service).replace("High_Error-Rate9", alertType)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.incidentId").value(id.toString()));

        verify(ingestionService).ingest(request);
    }

    @ParameterizedTest
    @MethodSource("invalidIdentifiers")
    void rejectsInvalidIdentifiers(String validValue, String invalidValue) throws Exception {
        mvc.perform(post("/api/v1/alerts").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ALERT.replace(validValue, invalidValue)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ingestionService);
    }

    static Stream<Arguments> invalidIdentifiers() {
        return Stream.of("Prometheus", "Payment.API", "High_Error-Rate9")
                .flatMap(value -> Stream.of("a".repeat(101), "abc🚨", " abc", "abc ", "a b", "abc/def")
                        .map(invalid -> Arguments.of(value, invalid)));
    }

    @Test
    void rejectsBlankSource() throws Exception {
        mvc.perform(post("/api/v1/alerts").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ALERT.replace("Prometheus", " ")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ingestionService);
    }

    @Test
    void rejectsMissingSeverity() throws Exception {
        mvc.perform(post("/api/v1/alerts").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ALERT.replace("\"severity\":\"CRITICAL\",", "")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ingestionService);
    }

    @Test
    void rejectsUnsupportedContentType() throws Exception {
        mvc.perform(post("/api/v1/alerts").contentType(MediaType.TEXT_PLAIN).content(VALID_ALERT))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(ingestionService);
    }

    @Test
    void rejectsUnsupportedAcceptForAlertIngestion() throws Exception {
        mvc.perform(post("/api/v1/alerts").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.TEXT_PLAIN).content(VALID_ALERT))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(ingestionService);
    }

    @Test
    void rejectsUnsupportedAcceptForIncidentRetrieval() throws Exception {
        mvc.perform(get("/api/v1/incidents/{id}", UUID.randomUUID()).accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable());

        verifyNoInteractions(queryService);
    }

    @Test
    void returnsIncidentWithAssociatedAlerts() throws Exception {
        UUID incidentId = UUID.randomUUID();
        UUID alertId = UUID.randomUUID();
        Instant timestamp = Instant.parse("2026-11-24T08:00:00Z");
        AlertResponse alert = new AlertResponse(alertId, "prometheus", "payment", "HIGH_ERROR_RATE",
                Severity.CRITICAL, "High error rate", timestamp, timestamp);
        when(queryService.findById(incidentId)).thenReturn(Optional.of(new IncidentResponse(
                incidentId, IncidentStatus.OPEN, Severity.CRITICAL, timestamp, timestamp, List.of(alert))));

        mvc.perform(get("/api/v1/incidents/{id}", incidentId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(incidentId.toString()))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.severity").value("CRITICAL"))
                .andExpect(jsonPath("$.createdAt").value(timestamp.toString()))
                .andExpect(jsonPath("$.updatedAt").value(timestamp.toString()))
                .andExpect(jsonPath("$.alerts.length()").value(1))
                .andExpect(jsonPath("$.alerts[0].id").value(alertId.toString()))
                .andExpect(jsonPath("$.alerts[0].alertType").value("HIGH_ERROR_RATE"))
                .andExpect(jsonPath("$.alerts[0].occurredAt").value(timestamp.toString()))
                .andExpect(jsonPath("$.alerts[0].receivedAt").value(timestamp.toString()));
    }

    @Test
    void returnsNotFoundForUnknownIncident() throws Exception {
        UUID id = UUID.randomUUID();
        when(queryService.findById(id)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/incidents/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsMalformedIncidentId() throws Exception {
        mvc.perform(get("/api/v1/incidents/{id}", "invalid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(queryService);
    }
}
