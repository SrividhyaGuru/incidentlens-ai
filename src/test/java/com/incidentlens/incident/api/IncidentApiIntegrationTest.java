package com.incidentlens.incident.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IncidentApiIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    private UUID incidentId;

    @AfterEach
    void removeTestRows() {
        if (incidentId != null) {
            jdbc.sql("DELETE FROM alerts WHERE incident_id = ?").param(incidentId).update();
            jdbc.sql("DELETE FROM incidents WHERE id = ?").param(incidentId).update();
        }
    }

    @Test
    void createsAndReadsIncidentWithPersistedAlert() throws Exception {
        String response = mvc.perform(post("/api/v1/alerts").contentType(MediaType.APPLICATION_JSON).content("""
                {"source":"prometheus","service":"payment","alertType":"HIGH_ERROR_RATE",
                 "severity":"CRITICAL","message":"High error rate"}
                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        incidentId = UUID.fromString(JsonPath.read(response, "$.incidentId"));

        UUID alertId = jdbc.sql("SELECT id FROM alerts WHERE incident_id = ?")
                .param(incidentId).query(UUID.class).single();

        mvc.perform(get("/api/v1/incidents/{id}", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(incidentId.toString()))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.severity").value("CRITICAL"))
                .andExpect(jsonPath("$.alerts.length()").value(1))
                .andExpect(jsonPath("$.alerts[0].id").value(alertId.toString()))
                .andExpect(jsonPath("$.alerts[0].source").value("prometheus"))
                .andExpect(jsonPath("$.alerts[0].service").value("payment"))
                .andExpect(jsonPath("$.alerts[0].alertType").value("HIGH_ERROR_RATE"))
                .andExpect(jsonPath("$.alerts[0].severity").value("CRITICAL"))
                .andExpect(jsonPath("$.alerts[0].message").value("High error rate"))
                .andExpect(jsonPath("$.alerts[0].occurredAt").value(nullValue()))
                .andExpect(jsonPath("$.alerts[0].receivedAt").isNotEmpty());
    }

    @Test
    void ordersAlertsByReceiptTimeThenId() throws Exception {
        incidentId = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO incidents (id, status, severity, created_at, updated_at)
                VALUES (?, 'OPEN', 'CRITICAL', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """).param(incidentId).update();

        long prefix = incidentId.getMostSignificantBits();
        UUID firstId = new UUID(prefix, 1);
        UUID secondId = new UUID(prefix, 2);
        UUID laterId = new UUID(prefix, 0);

        insertAlert(laterId, 2);
        insertAlert(secondId, 1);
        insertAlert(firstId, 1);

        mvc.perform(get("/api/v1/incidents/{id}", incidentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts.length()").value(3))
                .andExpect(jsonPath("$.alerts[0].id").value(firstId.toString()))
                .andExpect(jsonPath("$.alerts[1].id").value(secondId.toString()))
                .andExpect(jsonPath("$.alerts[2].id").value(laterId.toString()));
    }

    private void insertAlert(UUID id, int daysAfterEpoch) {
        assertEquals(1, jdbc.sql("""
                INSERT INTO alerts (id, incident_id, source, service, alert_type, severity, message, received_at)
                VALUES (?, ?, 'prometheus', 'payment', 'HIGH_ERROR_RATE', 'CRITICAL', 'High error rate',
                        TIMESTAMPTZ '1970-01-01 00:00:00+00' + ? * INTERVAL '1 day')
                """).params(id, incidentId, daysAfterEpoch).update());
    }
}
