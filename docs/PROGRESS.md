# Progress and handoff

Last updated: 2026-12-01

## Implemented

- `POST /api/v1/alerts` consumes and produces JSON and returns HTTP 201 with the incident ID. Each identifier
  (`source`, `service`, `alertType`) accepts 1–100 ASCII letters, digits, periods, underscores or hyphens and
  is preserved exactly as submitted. Comparisons are case-sensitive. The message accepts Unicode and
  `occurredAt` remains optional.
- `GET /api/v1/incidents/{id}` produces JSON and returns an incident with its alerts, or HTTP 404 for an unknown
  UUID. `IncidentQueryService` uses two queries in a read-only transaction. Alerts are ordered by
  `receivedAt ASC, id ASC`.
- Ingestion still creates one incident and one alert in a single transaction. Added
  `AlertIngestionTransactionIntegrationTest` to exercise PostgreSQL's source length constraint through the
  Spring-managed service. Independent JDBC queries verify both tables are empty in an isolated test schema,
  which is dropped after the test.

## Verification

- Java 21.0.13 and PostgreSQL 16.16. The new MVC suite produced 17 expected failures against the original
  implementation. After the fixes, the focused run passed 28 MVC cases and one ingestion unit test.
- Full Maven verification passed 33 tests with no failures or skips, including both API persistence tests,
  the rollback test and the startup smoke test. Spring Boot repackaged the jar successfully.
- In a temporary copy, removing the service-level transaction made the rollback test fail because one incident
  remained committed. The alert insert still failed with PostgreSQL SQLSTATE `22001`.
- Local Docker and PostgreSQL access required running outside the sandbox. Maven ran offline with local
  repository locking disabled and Mockito loaded as a Java agent for this environment.

  ```sh
  docker compose up -d --wait postgres
  JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw -o -Daether.syncContext.named.factory=noop \
    "-DargLine=-javaagent:$HOME/.m2/repository/org/mockito/mockito-core/5.20.0/mockito-core-5.20.0.jar" \
    verify
  ```

  The focused run used the same Maven options with `-Dtest=IncidentApiMvcTest,AlertIngestionServiceTest test`
  in place of `verify`.

## Next action

Review the working-tree diff locally. The next roadmap increment is to define and build synthetic cross-service
logs, metrics, traces and deployment fixtures.

The future investigation timeline orders events by `occurredAt` with `receivedAt` as the fallback. Correlation,
idempotency, pagination, global exception handling, stronger isolation and Bedrock integration are deferred.
Reports and approval remain planned. Verify the availability and relevance of `incidentlens-operational-kb`
before reuse.

## Handoff convention

Replace stale current-task notes after each meaningful increment. Record changed files, actual test commands/results,
unresolved issues and exact next action. Update roadmap or architecture only when decisions change. Do not store secrets
or personal information here.
