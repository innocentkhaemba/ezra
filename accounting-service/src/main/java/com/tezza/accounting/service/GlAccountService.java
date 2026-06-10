package com.tezza.accounting.service;

import com.tezza.accounting.api.dto.GlAccountDtos.CreateRequest;
import com.tezza.accounting.domain.GlAccount;
import com.tezza.accounting.repo.GlAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GlAccountService {

    private final GlAccountRepository repo;

    public List<GlAccount> findAll() {
        return repo.findAll();
    }

    public GlAccount findByCode(String code) {
        return repo.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("No account with code " + code));
    }

    @Transactional
    public GlAccount create(CreateRequest req) {
        if (repo.existsByCode(req.code())) {
            throw new IllegalArgumentException("Account code already exists: " + req.code());
        }
        return repo.save(new GlAccount(req.code(), req.name(), req.type()));
    }
}
