package com.incidentlens.evidence;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface EvidenceProvider {
    record Event(Instant at, String service, String kind, String orderId, Map<String, String> fields) {
        public Event {
            fields = Map.copyOf(fields);
        }

        public String field(String name) {
            return fields.get(name);
        }
    }

    record Result(List<Event> events, boolean complete) {
        public Result {
            events = List.copyOf(events);
        }
    }

    // Observations in [from, until), including observations exactly at asOf.
    Result search(String service, String kind, Instant from, Instant until, Instant asOf);

    // Transaction identifiers return the visible order history. Trace and job IDs match directly.
    List<Event> lookup(String id, Instant asOf);

    Set<String> upstream(String service);
    Set<String> downstream(String service);
}
