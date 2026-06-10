package com.tezza.product.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "product_fee")
@Getter
@Setter
@NoArgsConstructor
public class ProductFee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private LoanProduct product;

    @Column(nullable = false)
    private String name;

    @Column(name = "fee_type", nullable = false)
    private String feeType; // FLAT, PERCENT

    @Column(nullable = false)
    private BigDecimal value;
}
