package com.tezza.loan.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class CustomerClient {

    private final RestClient client;

    public CustomerClient(RestClient customerRestClient) {
        this.client = customerRestClient;
    }

    public record CustomerView(Long id, String fullName, String msisdn,
                               java.math.BigDecimal loanLimit, String status) {}

    /** Fetches a customer; throws if not found / unreachable. */
    public CustomerView getCustomer(Long id) {
        try {
            return client.get()
                    .uri("/api/customers/{id}", id)
                    .retrieve()
                    .body(CustomerView.class);
        } catch (RestClientResponseException ex) {
            throw new IllegalArgumentException("Customer " + id + " not found");
        }
    }
}
