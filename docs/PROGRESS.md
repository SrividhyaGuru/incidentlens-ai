# Progress and handoff

Last updated: 2026-12-18

## Implemented

- `POST /api/v1/alerts` consumes and produces JSON and returns HTTP 201 with the incident ID. Each identifier
  (`source`, `service`, `alertType`) accepts 1–100 ASCII letters, digits, periods, underscores or hyphens and
  is preserved exactly as submitted. Comparisons are case-sensitive. The message accepts Unicode and
  `occurredAt` remains optional.
- `GET /api/v1/incidents/{id}` produces JSON and returns an incident with its alerts, or HTTP 404 for an unknown
  UUID. `IncidentQueryService` uses two queries in a read-only transaction. Alerts are ordered by
  `receivedAt ASC, id ASC`.
- Ingestion still creates one incident and one alert in a single transaction. Added
  `AlertIngestionTransactionIT` to exercise PostgreSQL's source length constraint through the
  Spring-managed service. Independent JDBC queries verify both tables are empty in an isolated test schema,
  which is dropped after the test.

- Surefire runs tagged unit and MVC slice tests from `src/test/java`. Failsafe runs PostgreSQL integration
  tests from `src/test/integration/java`, including the full-context startup smoke test. Build Helper adds
  the integration test source root during `generate-test-sources`.

## Historical verification

- Java 21.0.13. The fast commands ran with `SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:1/incidentlens`.
  The endpoint refused connections, so the fast tests had no reachable datasource while the local Compose
  service was left running.
- The integration-only and full runs used the healthy local PostgreSQL 16.16 service.
- The initial sandboxed Maven invocation failed to open a local repository lock. Verification ran outside the
  sandbox. Mockito's dynamic-agent warning was non-blocking.

| Command | Surefire | Failsafe | Result |
| --- | ---: | ---: | --- |
| `./mvnw test` | 29 | — | Passed |
| `./mvnw test -Dgroups=unit` | 1 | — | Passed |
| `./mvnw test -Dgroups=slice` | 28 | — | Passed |
| `./mvnw verify -DskipUnitTests=true` | — | 4 | Passed |
| `./mvnw clean verify` | 29 | 4 | Passed |

The clean build ran all 33 existing cases once with zero failures, errors or skips. The integration cases
cover API persistence and ordering, transaction rollback and full application startup. Maven logged the
new integration source root registration. The effective POM confirmed the active Failsafe execution binds
both `integration-test` and `verify`. IntelliJ's graphical import was not exercised.

### Historical transaction mutation experiment

In a temporary copy, removing the service-level `@Transactional` annotation made the rollback test fail
because one incident remained committed. PostgreSQL still rejected the alert insert with SQLSTATE `22001`,
and no alert remained persisted.

## Accepted decision

Investigations will use architectural knowledge and observed runtime dependencies to scope evidence retrieval to
relevant services and expand it within explicit limits. See the [architecture decision](ARCHITECTURE.md#accepted-decision-topology-aware-evidence-driven-investigation)
for the rationale, tradeoffs and delivery stages. Bedrock Converse, Knowledge Base retrieval and runtime dependency
discovery are planned. Knowledge Base availability and relevance still need verification.

## Story 1 — retrieval and topology increment

Added EvidenceProvider, SyntheticEvidenceProvider, CheckoutScenario and CheckoutEvidenceTest.
Search uses [from, until) and includes observations at the investigation cutoff. Only the payment
deployment and rollback are populated. Fraud logs model an unavailable source. Immediate upstream
and downstream lookups use a static map. Positive transaction and trace lookups remain unverified.

After a sandbox Maven lock failure, the focused test initially failed compilation on missing types.
`./mvnw test -o -Dtest=CheckoutEvidenceTest` passed all 14 focused cases after splitting the two original tests
to follow the new AGENTS.md conventions. Before draft PR submission, `./mvnw clean verify -o`
passed 43 unit and MVC tests and 4 integration tests with no failures, errors or skips.

## Next action

Await owner review. After approval, write failing tests for a healthy checkout and its correlated
transaction and trace lookups at successive cutoffs. Bedrock Converse follows Story 1.

The future investigation timeline orders events by `occurredAt` with `receivedAt` as the fallback. Correlation,
idempotency, pagination, global exception handling and stronger isolation remain deferred. Reports and approval
remain planned.

## Handoff convention

Replace stale current-task notes after each meaningful increment. Record changed files, actual test commands/results,
unresolved issues and exact next action. Update roadmap or architecture only when decisions change. Do not store secrets
or personal information here.
