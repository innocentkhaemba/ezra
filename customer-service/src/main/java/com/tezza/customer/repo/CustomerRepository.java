package com.tezza.customer.repo;

import com.tezza.customer.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    boolean existsByMsisdn(String msisdn);
    boolean existsByNationalId(String nationalId);
}
