package com.tezza.events;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanBooked(
        String eventId,
        Instant occurredAt,
        Long loanId,
        Long customerId,
        String msisdn,
        BigDecimal principal,
        String currency
) implements DomainEvent {}
