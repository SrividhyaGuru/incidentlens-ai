package com.incidentlens.evidence;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static com.incidentlens.evidence.EvidenceProvider.Event;
import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class CheckoutEvidenceTest {
    private static final Instant BASELINE = Instant.parse("2026-12-01T09:30:00Z");
    private static final Instant DEPLOYMENT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant ALERT = Instant.parse("2026-12-01T10:05:00Z");
    private static final Instant ROLLBACK = Instant.parse("2026-12-01T10:20:00Z");
    private static final Instant REVIEW = Instant.parse("2026-12-01T10:35:00Z");

    private final EvidenceProvider source = new SyntheticEvidenceProvider();

    @Test
    void shouldRejectWindowWhenStartEqualsEnd() {
        assertThrows(IllegalArgumentException.class,
                () -> source.search("payment", "deployment", BASELINE, BASELINE, REVIEW));
    }

    @Test
    void shouldIncludeDeploymentWhenWindowStartsAtDeployment() {
        var result = source.search("payment", "deployment", DEPLOYMENT, ALERT, REVIEW);

        assertEquals(List.of(DEPLOYMENT), result.events().stream().map(Event::at).toList());
    }

    @Test
    void shouldExcludeDeploymentWhenWindowEndsAtDeployment() {
        var result = source.search("payment", "deployment", BASELINE, DEPLOYMENT, REVIEW);

        assertTrue(result.events().isEmpty());
    }

    @Test
    void shouldIncludeDeploymentWhenCutoffEqualsDeploymentTime() {
        var result = source.search("payment", "deployment", BASELINE, ALERT, DEPLOYMENT);

        assertEquals(List.of(DEPLOYMENT), result.events().stream().map(Event::at).toList());
    }

    @Test
    void shouldHideRollbackWhenInvestigatingAtAlertTime() {
        var result = source.search("payment", "deployment", BASELINE, REVIEW, ALERT);

        assertEquals(List.of(DEPLOYMENT), result.events().stream().map(Event::at).toList());
    }

    @Test
    void shouldReturnDeploymentThenRollbackWhenBothAreVisible() {
        var result = source.search("payment", "deployment", BASELINE, REVIEW, REVIEW);

        assertEquals(List.of(DEPLOYMENT, ROLLBACK), result.events().stream().map(Event::at).toList());
        assertEquals("2.4.0", result.events().getFirst().field("version"));
        assertEquals("rollback", result.events().getLast().field("action"));
    }

    @Test
    void shouldReproducePaymentDeploymentsWhenScenarioIsRegenerated() {
        var original = source.search("payment", "deployment", BASELINE, REVIEW, REVIEW);

        var regenerated = new SyntheticEvidenceProvider().search("payment", "deployment", BASELINE, REVIEW, REVIEW);

        assertEquals(original, regenerated);
    }

    @Test
    void shouldReturnNoEvidenceWhenIdentifierIsUnknown() {
        var history = source.lookup("unknown-order", REVIEW);

        assertTrue(history.isEmpty());
    }

    @Test
    void shouldReturnCompleteEmptyResultWhenServiceIsUnknown() {
        var result = source.search("unknown-service", "log", BASELINE, REVIEW, REVIEW);

        assertTrue(result.complete());
        assertTrue(result.events().isEmpty());
    }

    @Test
    void shouldMarkResultIncompleteWhenFraudLogsAreUnavailable() {
        var result = source.search("fraud", "log", BASELINE, REVIEW, REVIEW);

        assertFalse(result.complete());
        assertTrue(result.events().isEmpty());
    }

    @Test
    void shouldReturnImmediateCallersWhenLookingUpPaymentUpstream() {
        var callers = source.upstream("payment");

        assertEquals(Set.of("order", "gateway"), callers);
    }

    @Test
    void shouldReturnImmediateDependenciesWhenLookingUpPaymentDownstream() {
        var dependencies = source.downstream("payment");

        assertEquals(Set.of("fraud", "gateway", "payment-db", "broker"), dependencies);
    }

    @Test
    void shouldReturnOrderConsumerWhenLookingUpBrokerDownstream() {
        var consumers = source.downstream("broker");

        assertEquals(Set.of("order"), consumers);
    }

    @Test
    void shouldReturnNoCallersWhenServiceIsUnknown() {
        var callers = source.upstream("unknown-service");

        assertTrue(callers.isEmpty());
    }
}
