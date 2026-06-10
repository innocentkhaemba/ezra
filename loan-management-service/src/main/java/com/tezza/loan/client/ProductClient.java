package com.tezza.loan.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;

@Component
public class ProductClient {

    private final RestClient client;

    public ProductClient(RestClient productRestClient) {
        this.client = productRestClient;
    }

    public record ProductView(
            Long id,
            String code,
            String name,
            BigDecimal interestRate,
            Integer termMonths,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            boolean active
    ) {}

    public ProductView getProduct(Long id) {
        try {
            return client.get()
                    .uri("/api/products/{id}", id)
                    .retrieve()
                    .body(ProductView.class);
        } catch (RestClientResponseException ex) {
            throw new IllegalArgumentException("Product " + id + " not found");
        }
    }
}
