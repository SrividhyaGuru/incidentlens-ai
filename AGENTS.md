# IncidentLens AI — Agent instructions

## Mission and context

Build a minimum demonstrable AI-assisted incident investigation platform for distributed backend systems. IncidentLens
itself is a modular monolith. Read `docs/ROADMAP.md`, `docs/ARCHITECTURE.md` and `docs/PROGRESS.md` before starting.
Inspect the current code and Git status; ask about local changes you cannot see. Code and tests describe actual
behavior; documentation distinguishes decisions from plans. Flag discrepancies rather than guessing.

## Engineering rules

- Java 21, Spring Boot 4.0.9, Maven Wrapper, PostgreSQL, Flyway. Use feature-based packages and a modular monolith.
- Keep changes focused on the assigned task. Avoid speculative abstractions, extra infrastructure and dependencies. Ask
  before changing scope or architecture.
- Use constructor injection, explicit transaction boundaries, validated API DTOs and deliberate error handling. Do not
  serialize JPA entities directly. Never rewrite applied Flyway migrations.
- Use focused tests for business rules, HTTP contracts and persistence. Unit tests should not require a database. Verify
  actual PostgreSQL behavior with integration tests where relevant.
- Never expose credentials, real production data or sensitive logs. Use synthetic evidence and environment-based AWS
  configuration. No autonomous remediation.

## Workflow

1. Inspect relevant files and propose a small implementation plan with acceptance criteria.
2. Implement the smallest coherent increment; explain important tradeoffs.
3. Run relevant focused tests with `./mvnw` during development and `./mvnw clean verify` before feature handover.
   Report commands, results and anything the environment prevented you from running.
4. Update progress after meaningful increments and architecture/roadmap only when decisions change. Record unfinished
   work and the exact next action before stopping.
5. Show the diff and suggest a commit message. Do not commit, push, open a PR or modify remote branches without explicit
   approval. Preserve user changes.

## Branches and pull requests

- Start each story on a short-lived branch from `main` and open a pull request targeting `main` for independent
  engineering review. The project owner retains merge authority. Obtain explicit authorization before merging.
- Use GitHub's **Rebase and merge** for authorized merges to keep `main` linear while preserving individual
  implementation and review follow-up commits. GitHub creates new commit hashes on `main` and retains the
  detailed review discussions in the PR. Never rewrite history already integrated into `main`.
- Disclose AI assistance in the PR description. Record implementation decisions, assumptions, trade-offs and actual
  verification results, including checks that were skipped or blocked.
- Preserve the initial implementation commit and address independent review findings in separate follow-up commits.
  Obtain explicit approval before amending, squashing or force-pushing in a way that rewrites review history.
- Keep review discussions open until their concerns have been addressed and confirmed. Record only review comments,
  approvals and test results that actually occurred.

## Test-driven development

- Let human-approved acceptance criteria drive small, independently verifiable increments. Pause for owner
  review at each meaningful commit boundary before continuing.
- Follow Red–Green–Refactor. Run a focused test and confirm it fails for the intended reason. Write the
  simplest code that passes, then refactor and rerun the tests. Protect existing behaviour before changing it.
- Never weaken assertions or change expected behaviour just to make tests pass.
- Treat difficult-to-write tests as feedback on production code design. Reconsider responsibilities and coupling.
- Follow YAGNI, simplicity and evolutionary design. Introduce abstractions only when current requirements need them.

## Test conventions

- Treat tests as living documentation of expected system behaviour. Verify observable outcomes and avoid
  coupling tests to implementation details. Name methods `should<ExpectedBehaviour>When<Condition>`.
- Test one logical behaviour per test. Use multiple related assertions where they clarify that behaviour.
  Split independently verifiable behaviours into separate tests.
- Use Given–When–Then or Arrange–Act–Assert with meaningful domain names and readable test data.
- Make expected behaviour explicit in assertions. Avoid helpers and abstractions that obscure test intent.
- Use pure unit tests for business rules and isolated logic. Put them under `src/test/java` in the corresponding
  production package, name them `*Test.java`, and add `@Tag("unit")`.
- Use Spring MVC slice tests for HTTP contracts such as routing, validation and serialization. Put them under
  `src/test/java` in the corresponding production package, name them `*Test.java`, and add `@Tag("slice")`.
- Keep unit and slice tests independent of external infrastructure. Use integration tests for behavior that depends on
  the full application context or infrastructure. Put them under `src/test/integration/java` in the corresponding
  production package and name them `*IT.java`.
- Use real infrastructure where appropriate, including PostgreSQL for migrations, persistence and transaction behavior.
  Isolate test data, clean it up even on failure, and preserve the production transaction boundaries under test.
- Keep live, potentially chargeable AWS calls out of the default automated test suite. See the README for focused test
  commands and local PostgreSQL setup.

The project owner makes engineering decisions. Agents are interchangeable; durable context belongs in the repository.
Keep documentation factual and concise.
