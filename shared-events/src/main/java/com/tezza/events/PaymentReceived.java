package com.tezza.events;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentReceived(
        String eventId,
        Instant occurredAt,
        Long loanId,
        Long customerId,
        String msisdn,
        BigDecimal amount,
        BigDecimal principalPortion,
        BigDecimal interestPortion,
        String currency
) implements DomainEvent {}
