package com.tezza.product.repo;

import com.tezza.product.domain.LoanProduct;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanProductRepository extends JpaRepository<LoanProduct, Long> {
    boolean existsByCode(String code);
}
