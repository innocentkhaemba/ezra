package com.tezza.events;

import java.time.Instant;

/**
 * Common envelope contract for every event. {@code eventId} lets consumers
 * deduplicate (idempotency); {@code occurredAt} records when it happened.
 */
public interface DomainEvent {
    String eventId();
    Instant occurredAt();
}
