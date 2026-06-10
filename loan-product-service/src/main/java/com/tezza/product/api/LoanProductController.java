package com.tezza.product.api;

import com.tezza.product.api.dto.ProductDtos.*;
import com.tezza.product.domain.LoanProduct;
import com.tezza.product.service.LoanProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class LoanProductController {

    private final LoanProductService service;

    @GetMapping
    public List<Response> list() {
        return service.findAll().stream().map(LoanProductController::toResponse).toList();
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

    @PatchMapping("/{id}/active")
    public Response setActive(@PathVariable Long id, @RequestParam boolean value) {
        return toResponse(service.setActive(id, value));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    static Response toResponse(LoanProduct p) {
        List<FeeResponse> fees = p.getFees().stream()
                .map(f -> new FeeResponse(f.getId(), f.getName(), f.getFeeType(), f.getValue()))
                .toList();
        return new Response(p.getId(), p.getCode(), p.getName(), p.getInterestRate(),
                p.getTermMonths(), p.getMinAmount(), p.getMaxAmount(),
                p.getRepaymentFrequency(), p.isActive(), fees);
    }
}
