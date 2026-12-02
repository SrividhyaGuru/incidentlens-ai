# Architecture

## Goal

IncidentLens AI is an AI-assisted incident investigation platform designed to help engineers diagnose production
incidents in distributed backend systems.

It is designed to correlate alerts, logs, metrics, distributed traces, deployment events and operational runbooks across
relevant services to identify probable root causes, generate evidence-grounded incident reports and recommend remediation
actions subject to human approval.

IncidentLens AI itself is a modular monolith; the environment it investigates is a distributed system. The MVP uses
simulated distributed-system telemetry rather than requiring a fully deployed microservices environment. Operational
evidence providers should support future integration with real observability platforms without speculative abstractions.

## Current implementation

Java 21 / Spring Boot 4.0.9 modular monolith; Maven, Spring Data JPA, PostgreSQL and Flyway. Local PostgreSQL runs via
Docker Compose. Feature packages separate API, service, domain and persistence concerns.

- Incident: UUID, OPEN/RESOLVED status, severity and timestamps.
- Alert: UUID, incident foreign key, source, service, alert type, severity, message, optional occurrence time and server
  receipt time.
- Many alerts may belong to one incident. Alert references Incident with a lazy many-to-one relationship; persistence is
  explicit.
- `AlertIngestionService.ingest` saves a new incident and alert within one transaction and returns the incident ID.
  Currently one incident is created per alert.
- Flyway owns schema evolution; applied migrations are immutable.

## MVP API contract

- `POST /api/v1/alerts` consumes and produces `application/json` and returns HTTP 201 with the incident ID.
  The required identifiers `source`, `service` and `alertType` each accept 1–100 ASCII characters from
  `[a-zA-Z0-9._-]`. The API preserves identifiers exactly as submitted and comparisons are case-sensitive.
  The required human-readable `message` accepts Unicode. `occurredAt` is optional.
- `GET /api/v1/incidents/{id}` produces `application/json` and returns HTTP 200 for an existing incident or
  HTTP 404 for an unknown UUID. Alerts are ordered by `receivedAt ASC, id ASC`.
- A future investigation timeline must order events by `occurredAt`, falling back to `receivedAt` when the
  occurrence time is absent.

## Target MVP flow (planned)

```mermaid
flowchart TD
    A[Alert source] --> B[Spring Boot ingestion API]
    B --> C[(PostgreSQL)]
    C --> D[Investigation orchestration and service scoping]
    D --> E[Targeted retrieval of synthetic logs, metrics, traces and deployments]
    D --> F[Architecture and runbook retrieval through Bedrock Knowledge Base]
    E --> G[AWS Bedrock Converse]
    F --> G
    G -->|Targeted tool requests for evidence| D
    G --> H[Structured investigation report]
    H --> I[Human approval of proposed remediation]
```

The application owns incident state, evidence retrieval, validation and approval. Bedrock assists reasoning, not
authoritative state changes. Evidence references, uncertainty and missing evidence must be visible in reports. Model
output is untrusted; validate it before use. Approval is recorded by the application; the MVP need not execute real
remediation.

## Accepted decision: Topology-aware, evidence-driven investigation

Investigations will retrieve operational evidence from services relevant to the incident. Architecture documents and
diagrams describe service responsibilities and dependencies, but can lag behind system changes. Distributed traces can
corroborate documented dependencies and reveal previously unknown relationships. Sampling, instrumentation gaps and
unavailable telemetry can obscure dependencies, so an absent trace alone cannot rule out a relationship. Combining these
sources focuses retrieval, improves confidence in the findings and limits investigation cost.

The planned investigation starts with the alerting service and uses architectural knowledge retrieved through RAG to
guide the initial scope. It uses distributed traces to validate and discover observed service dependencies, then
examines relevant upstream and downstream services. Hypotheses and supporting evidence guide further expansion.
Tool calls retrieve targeted logs, metrics, traces and deployment events. The application bounds investigations by
time window, service count, traversal depth, tool call count and token budget. These limits can leave some hypotheses
unresolved. Reports must state uncertainty, missing evidence and discrepancies between documented and observed
dependencies.

### Planned implementation sequence

1. Build synthetic operational evidence, a deterministic static service dependency map and targeted retrieval. The
   static map is an intermediate MVP mechanism for scoping retrieval. Long-term scope will draw on architectural
   knowledge and observed runtime evidence.
2. Integrate AWS Bedrock Converse with evidence selected by the application.
3. Verify Knowledge Base availability and relevance, then add retrieval for architectural documentation and
   operational runbooks if feasible.
4. Add iterative tool calling and runtime dependency discovery to expand investigations as evidence warrants.

## Decisions and tradeoffs

- Modular monolith first: simpler delivery and transactions; split services only if justified later.
- PostgreSQL as durable state; no additional messaging or caching infrastructure for the MVP.
- Start with synchronous HTTP ingestion; keep external AI calls outside ingestion transactions.
- Use realistic synthetic operational evidence (logs, metrics, distributed traces and deployment events) to simulate
  incidents across distributed services for the MVP.
- The candidate for reuse is the AWS Bedrock Knowledge Base `incidentlens-operational-kb` from earlier work,
  previously in `eu-north-1`. Verify availability and relevance before integrating it for operational runbooks,
  troubleshooting procedures and service architecture documentation.
- Keep incident-specific operational evidence separate from static knowledge retrieved through RAG. Use historical
  runbook examples as background and ground current incident findings in incident-specific evidence. The MVP plans
  to run investigations through Bedrock using simulated telemetry.
- Planned correlation: match service and alert type within a defined window; attach to an OPEN incident or consider
  reopening a recently resolved incident (initial proposal: two minutes). Finalize semantics and concurrency safeguards
  before implementation.
- Planned idempotency: define a stable source event identifier and enforce uniqueness atomically; test duplicate
  delivery and concurrent requests. Do not confuse deduplication with correlation.
- Use bounded AI requests, explicit timeouts, safe error handling and cost-conscious AWS configuration.
