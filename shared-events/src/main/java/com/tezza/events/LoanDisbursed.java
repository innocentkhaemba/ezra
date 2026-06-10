package com.tezza.events;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanDisbursed(
        String eventId,
        Instant occurredAt,
        Long loanId,
        Long customerId,
        String msisdn,
        BigDecimal amount,
        String currency
) implements DomainEvent {}
