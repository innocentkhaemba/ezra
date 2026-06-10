package com.tezza.events;

import java.time.Instant;

public record CustomerRegistered(
        String eventId,
        Instant occurredAt,
        Long customerId,
        String fullName,
        String msisdn
) implements DomainEvent {}
