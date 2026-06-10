package com.tezza.accounting.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "journal")
@Getter
@Setter
@NoArgsConstructor
public class Journal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String reference;

    private String description;

    /** Originating event id; null for manually posted journals. Enforces idempotency. */
    @Column(name = "source_event")
    private String sourceEvent;

    @Column(name = "posted_at", nullable = false)
    private Instant postedAt = Instant.now();

    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    private List<JournalEntry> entries = new ArrayList<>();

    public void addEntry(String accountCode, Direction direction, BigDecimal amount) {
        JournalEntry entry = new JournalEntry(this, accountCode, direction, amount);
        entries.add(entry);
    }

    /** A journal is valid only when total debits equal total credits. */
    public boolean isBalanced() {
        BigDecimal debits = sum(Direction.DEBIT);
        BigDecimal credits = sum(Direction.CREDIT);
        return debits.compareTo(credits) == 0 && debits.signum() > 0;
    }

    private BigDecimal sum(Direction direction) {
        return entries.stream()
                .filter(e -> e.getDirection() == direction)
                .map(JournalEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
