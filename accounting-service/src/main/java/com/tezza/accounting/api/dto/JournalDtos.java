package com.tezza.accounting.api.dto;

import com.tezza.accounting.domain.Direction;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class JournalDtos {

    public record EntryRequest(
            @NotBlank String accountCode,
            @NotNull Direction direction,
            @NotNull @Positive BigDecimal amount
    ) {}

    public record CreateRequest(
            @NotBlank String reference,
            String description,
            @NotEmpty @Valid List<EntryRequest> entries
    ) {}

    public record EntryResponse(String accountCode, Direction direction, BigDecimal amount) {}

    public record Response(
            Long id,
            String reference,
            String description,
            String sourceEvent,
            Instant postedAt,
            List<EntryResponse> entries
    ) {}
}
