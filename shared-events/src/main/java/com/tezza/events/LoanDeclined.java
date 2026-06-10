package com.tezza.events;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanDeclined(
        String eventId,
        Instant occurredAt,
        Long loanId,
        Long customerId,
        String msisdn,
        BigDecimal principal,
        String currency,
        String reason
) implements DomainEvent {}
