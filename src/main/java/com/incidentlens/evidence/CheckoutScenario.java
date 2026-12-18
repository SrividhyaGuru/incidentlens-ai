package com.incidentlens.evidence;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.incidentlens.evidence.EvidenceProvider.Event;

final class CheckoutScenario {
    private static Instant at(String time) {
        return Instant.parse("2026-12-01T" + time + "Z");
    }

    static List<Event> generate() {
        return List.of(new Event(at("10:00:00"), "payment", "deployment", null,
                Map.of("version", "2.4.0", "poolBefore", "50", "poolAfter", "5")),
                new Event(at("10:20:00"), "payment", "deployment", null,
                        Map.of("action", "rollback", "poolBefore", "5", "poolAfter", "50")));
    }
}
