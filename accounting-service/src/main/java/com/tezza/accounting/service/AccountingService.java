package com.tezza.accounting.service;

import com.tezza.accounting.domain.*;
import com.tezza.accounting.repo.GlAccountRepository;
import com.tezza.accounting.repo.JournalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/** Posts balanced journals and keeps GL account balances in sync. */
@Service
@RequiredArgsConstructor
public class AccountingService {

    private final JournalRepository journalRepo;
    private final GlAccountRepository accountRepo;

    /**
     * Persists a journal after validating it balances, then applies each entry
     * to its account balance. Idempotent on {@code sourceEvent}: a journal whose
     * event was already posted is skipped.
     */
    @Transactional
    public Journal post(Journal journal) {
        if (journal.getSourceEvent() != null
                && journalRepo.existsBySourceEvent(journal.getSourceEvent())) {
            return journal; // already processed — no double posting
        }
        if (!journal.isBalanced()) {
            throw new IllegalArgumentException("Journal does not balance: " + journal.getReference());
        }
        for (JournalEntry entry : journal.getEntries()) {
            applyToBalance(entry);
        }
        return journalRepo.save(journal);
    }

    private void applyToBalance(JournalEntry entry) {
        GlAccount account = accountRepo.findByCode(entry.getAccountCode())
                .orElseThrow(() -> new IllegalArgumentException("Unknown account: " + entry.getAccountCode()));
        BigDecimal delta = signedDelta(account.getType(), entry.getDirection(), entry.getAmount());
        account.setBalance(account.getBalance().add(delta));
    }

    /**
     * Debits increase ASSET/EXPENSE and decrease the rest; credits do the
     * opposite. Returns the signed change to apply to the account balance.
     */
    private BigDecimal signedDelta(AccountType type, Direction direction, BigDecimal amount) {
        boolean debitNormal = type == AccountType.ASSET || type == AccountType.EXPENSE;
        boolean increases = (direction == Direction.DEBIT) == debitNormal;
        return increases ? amount : amount.negate();
    }
}
