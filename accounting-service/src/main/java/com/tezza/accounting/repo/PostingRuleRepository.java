package com.tezza.accounting.repo;

import com.tezza.accounting.domain.PostingRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PostingRuleRepository extends JpaRepository<PostingRule, Long> {
    Optional<PostingRule> findByEventType(String eventType);
}
