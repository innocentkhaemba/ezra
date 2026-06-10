package com.tezza.customer.api;

import com.tezza.customer.api.dto.CustomerDtos.*;
import com.tezza.customer.domain.Customer;
import com.tezza.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService service;

    @GetMapping
    public List<Response> list() {
        return service.findAll().stream().map(CustomerController::toResponse).toList();
    }

    @GetMapping("/{id}")
    public Response get(@PathVariable Long id) {
        return toResponse(service.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Response create(@Valid @RequestBody CreateRequest req) {
        return toResponse(service.create(req));
    }

    @PutMapping("/{id}")
    public Response update(@PathVariable Long id, @Valid @RequestBody UpdateRequest req) {
        return toResponse(service.update(id, req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    static Response toResponse(Customer c) {
        return new Response(c.getId(), c.getFullName(), c.getMsisdn(),
                c.getEmail(), c.getNationalId(), c.getLoanLimit(), c.getStatus());
    }
}
