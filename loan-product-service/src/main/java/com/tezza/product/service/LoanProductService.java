package com.tezza.product.service;

import com.tezza.product.api.dto.ProductDtos.CreateRequest;
import com.tezza.product.domain.LoanProduct;
import com.tezza.product.domain.ProductFee;
import com.tezza.product.repo.LoanProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanProductService {

    private final LoanProductRepository repo;

    public List<LoanProduct> findAll() {
        return repo.findAll();
    }

    public LoanProduct findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No product " + id));
    }

    @Transactional
    public LoanProduct create(CreateRequest req) {
        if (repo.existsByCode(req.code())) {
            throw new IllegalArgumentException("Product code already exists: " + req.code());
        }
        if (req.maxAmount().compareTo(req.minAmount()) < 0) {
            throw new IllegalArgumentException("maxAmount must be >= minAmount");
        }
        LoanProduct p = new LoanProduct();
        p.setCode(req.code());
        p.setName(req.name());
        p.setInterestRate(req.interestRate());
        p.setTermMonths(req.termMonths());
        p.setMinAmount(req.minAmount());
        p.setMaxAmount(req.maxAmount());
        if (req.repaymentFrequency() != null) {
            p.setRepaymentFrequency(req.repaymentFrequency());
        }
        if (req.fees() != null) {
            req.fees().forEach(f -> {
                ProductFee fee = new ProductFee();
                fee.setProduct(p);
                fee.setName(f.name());
                fee.setFeeType(f.feeType());
                fee.setValue(f.value());
                p.getFees().add(fee);
            });
        }
        return repo.save(p);
    }

    @Transactional
    public LoanProduct setActive(Long id, boolean active) {
        LoanProduct p = findById(id);
        p.setActive(active);
        return p;
    }

    @Transactional
    public void delete(Long id) {
        repo.deleteById(id);
    }
}
