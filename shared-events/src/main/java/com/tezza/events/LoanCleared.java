package com.tezza.events;

import java.time.Instant;

public record LoanCleared(
        String eventId,
        Instant occurredAt,
        Long loanId,
        Long customerId,
        String msisdn
) implements DomainEvent {}
