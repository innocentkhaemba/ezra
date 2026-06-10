package com.tezza.accounting.repo;

import com.tezza.accounting.domain.Journal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalRepository extends JpaRepository<Journal, Long> {
    boolean existsBySourceEvent(String sourceEvent);
}
