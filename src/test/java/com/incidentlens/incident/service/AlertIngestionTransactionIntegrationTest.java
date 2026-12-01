package com.incidentlens.incident.service;

import com.incidentlens.incident.api.AlertRequest;
import com.incidentlens.incident.domain.Severity;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class AlertIngestionTransactionIntegrationTest {
    private static final String SCHEMA = "ingestion_rollback_" + UUID.randomUUID().toString().replace("-", "");

    @Autowired
    private AlertIngestionService ingestionService;

    @Autowired
    private JdbcClient jdbc;

    @DynamicPropertySource
    static void configureSchema(DynamicPropertyRegistry properties) {
        properties.add("spring.flyway.default-schema", () -> SCHEMA);
        properties.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
    }

    @AfterAll
    static void removeTestSchema(@Autowired JdbcClient jdbc) {
        jdbc.sql("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE").update();
    }

    @Test
    void rollsBackIncidentWhenAlertExceedsDatabaseSourceLength() {
        AlertRequest request = new AlertRequest("a".repeat(101), "Payment", "High_Error-Rate",
                Severity.CRITICAL, "Synthetic alert", null);

        DataIntegrityViolationException failure = assertThrows(DataIntegrityViolationException.class,
                () -> ingestionService.ingest(request));

        assertAll(
                () -> assertEquals("22001", assertInstanceOf(SQLException.class, failure.getMostSpecificCause())
                        .getSQLState()),
                () -> assertEquals(0L, jdbc.sql("SELECT count(*) FROM " + SCHEMA + ".incidents")
                        .query(Long.class).single(), "An incident survived the failed ingestion"),
                () -> assertEquals(0L, jdbc.sql("SELECT count(*) FROM " + SCHEMA + ".alerts")
                        .query(Long.class).single(), "An alert survived the failed ingestion"));
    }
}
