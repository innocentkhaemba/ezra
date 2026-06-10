package com.tezza.loan.api;

import com.tezza.loan.api.dto.LoanDtos.*;
import com.tezza.loan.domain.Loan;
import com.tezza.loan.service.LoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService service;

    @GetMapping
    public List<Response> list() {
        return service.findAll().stream().map(LoanController::toResponse).toList();
    }

    @GetMapping("/{id}")
    public Response get(@PathVariable Long id) {
        return toResponse(service.findById(id));
    }

    /**
     * Applies for a loan. If the principal is within the customer's loan limit
     * the loan is disbursed immediately (status DISBURSED); otherwise it is
     * DECLINED and a not-eligible SMS is sent.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Response apply(@Valid @RequestBody BookRequest req) {
        return toResponse(service.apply(req.customerId(), req.productId(), req.principal()));
    }

    @PostMapping("/{id}/payments")
    public Response pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest req) {
        return toResponse(service.pay(id, req.amount()));
    }

    static Response toResponse(Loan loan) {
        List<ScheduleLine> schedule = loan.getSchedule().stream()
                .map(s -> new ScheduleLine(s.getInstallmentNumber(), s.getDueDate(),
                        s.getPrincipalDue(), s.getInterestDue(), s.isPaid()))
                .toList();
        return new Response(loan.getId(), loan.getCustomerId(), loan.getProductId(),
                loan.getMsisdn(), loan.getPrincipal(), loan.getInterestRate(),
                loan.getTermMonths(), loan.getCurrency(), loan.getStatus(),
                loan.getOutstandingPrincipal(), loan.getOutstandingInterest(), schedule);
    }
}
