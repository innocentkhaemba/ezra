package com.tezza.accounting.repo;

import com.tezza.accounting.domain.GlAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GlAccountRepository extends JpaRepository<GlAccount, Long> {
    Optional<GlAccount> findByCode(String code);
    boolean existsByCode(String code);
}
