package com.incidentlens.evidence;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
final class SyntheticEvidenceProvider implements EvidenceProvider {
    private static final Map<String, Set<String>> DEPENDENCIES = Map.of(
            "order", Set.of("payment", "order-db"),
            "payment", Set.of("fraud", "gateway", "payment-db", "broker"),
            "fraud", Set.of("fraud-db"),
            "gateway", Set.of("payment"),
            "broker", Set.of("order"));
    private static final Set<String> TRANSACTION_KEYS = Set.of("attemptId", "merchantRef", "idempotencyKey",
            "gatewayRef", "paymentId", "eventId", "deliveryId");

    private final List<Event> events = CheckoutScenario.generate();

    @Override
    public Result search(String service, String kind, Instant from, Instant until, Instant asOf) {
        Objects.requireNonNull(asOf);
        if (!from.isBefore(until)) {
            throw new IllegalArgumentException("Expected from < until");
        }
        boolean unavailable = "fraud".equals(service) && "log".equals(kind);
        return new Result(events.stream()
                .filter(e -> e.service().equals(service) && e.kind().equals(kind))
                .filter(e -> !e.at().isBefore(from) && e.at().isBefore(until) && !e.at().isAfter(asOf))
                .toList(), !unavailable);
    }

    @Override
    public List<Event> lookup(String id, Instant asOf) {
        Objects.requireNonNull(asOf);
        if (id.isBlank()) {
            return List.of();
        }
        var visible = events.stream().filter(e -> !e.at().isAfter(asOf)).toList();
        var orders = visible.stream().filter(e -> e.orderId() != null)
                .filter(e -> id.equals(e.orderId()) || TRANSACTION_KEYS.stream().anyMatch(k -> id.equals(e.field(k))))
                .map(Event::orderId).collect(Collectors.toSet());
        return visible.stream().filter(e -> orders.contains(e.orderId()) || id.equals(e.field("traceId"))
                || id.equals(e.field("jobId"))).toList();
    }

    @Override
    public Set<String> upstream(String service) {
        return DEPENDENCIES.keySet().stream().filter(s -> downstream(s).contains(service))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Set<String> downstream(String service) {
        return DEPENDENCIES.getOrDefault(service, Set.of());
    }
}
