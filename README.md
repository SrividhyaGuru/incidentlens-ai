# IncidentLens AI

IncidentLens AI is a Java 21 and Spring Boot application for investigating incidents in distributed systems. See
[Architecture](docs/ARCHITECTURE.md) for the current API contract and planned investigation flow.

## Tests

Test packages mirror the production packages.

| Category | Source directory | Class name and tag | Runner |
| --- | --- | --- | --- |
| Unit | `src/test/java` | `*Test.java`, `@Tag("unit")` | Maven Surefire |
| Spring MVC slice | `src/test/java` | `*Test.java`, `@Tag("slice")` | Maven Surefire |
| Integration | `src/test/integration/java` | `*IT.java` | Maven Failsafe |

Build Helper registers the integration directory as a test source root for Maven and IntelliJ IDEA's Maven import.
Reload the Maven project in IntelliJ after changing test source roots.

Use Java 21. Unit and slice tests run without PostgreSQL or other external infrastructure.

```sh
./mvnw test                     # Unit and slice tests
./mvnw test -Dgroups=unit        # Unit tests only
./mvnw test -Dgroups=slice       # Slice tests only
```

Start the local PostgreSQL service before running integration tests. The application startup smoke test also uses
PostgreSQL because it starts the full Spring context and runs Flyway.

```sh
docker compose up -d --wait postgres
./mvnw verify -DskipUnitTests=true  # Integration tests only
./mvnw clean verify                # Unit, slice and integration tests
```

Run focused tests while developing and full verification before handing over a feature. Integration tests should
isolate and clean up their data and preserve the production transaction boundaries they verify. The default suite
runs without live AWS calls. See [Agent instructions](AGENTS.md) for the test conventions.
