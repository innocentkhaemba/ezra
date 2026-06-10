package com.tezza.customer.service;

import com.tezza.customer.api.dto.CustomerDtos.CreateRequest;
import com.tezza.customer.api.dto.CustomerDtos.UpdateRequest;
import com.tezza.customer.domain.Customer;
import com.tezza.customer.messaging.EventPublisher;
import com.tezza.customer.repo.CustomerRepository;
import com.tezza.events.CustomerRegistered;
import com.tezza.events.Messaging;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository repo;
    private final EventPublisher events;

    public List<Customer> findAll() {
        return repo.findAll();
    }

    public Customer findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No customer " + id));
    }

    @Transactional
    public Customer create(CreateRequest req) {
        if (repo.existsByMsisdn(req.msisdn())) {
            throw new IllegalArgumentException("msisdn already registered: " + req.msisdn());
        }
        if (repo.existsByNationalId(req.nationalId())) {
            throw new IllegalArgumentException("nationalId already registered: " + req.nationalId());
        }
        Customer c = new Customer();
        c.setFullName(req.fullName());
        c.setMsisdn(req.msisdn());
        c.setEmail(req.email());
        c.setNationalId(req.nationalId());
        c.setLoanLimit(req.loanLimit());
        Customer saved = repo.save(c);

        events.publish(Messaging.CUSTOMER_REGISTERED,
                new CustomerRegistered(UUID.randomUUID().toString(), Instant.now(),
                        saved.getId(), saved.getFullName(), saved.getMsisdn()));
        return saved;
    }

    @Transactional
    public Customer update(Long id, UpdateRequest req) {
        Customer c = findById(id);
        c.setFullName(req.fullName());
        c.setEmail(req.email());
        c.setLoanLimit(req.loanLimit());
        c.setStatus(req.status());
        return c;
    }

    @Transactional
    public void delete(Long id) {
        repo.deleteById(id);
    }
}
