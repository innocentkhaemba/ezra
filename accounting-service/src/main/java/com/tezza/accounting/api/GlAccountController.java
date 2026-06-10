package com.tezza.accounting.api;

import com.tezza.accounting.api.dto.GlAccountDtos.CreateRequest;
import com.tezza.accounting.api.dto.GlAccountDtos.Response;
import com.tezza.accounting.domain.GlAccount;
import com.tezza.accounting.service.GlAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/gl-accounts")
@RequiredArgsConstructor
public class GlAccountController {

    private final GlAccountService service;

    @GetMapping
    public List<Response> list() {
        return service.findAll().stream().map(GlAccountController::toResponse).toList();
    }

    @GetMapping("/{code}")
    public Response get(@PathVariable String code) {
        return toResponse(service.findByCode(code));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Response create(@Valid @RequestBody CreateRequest req) {
        return toResponse(service.create(req));
    }

    static Response toResponse(GlAccount a) {
        return new Response(a.getId(), a.getCode(), a.getName(), a.getType(), a.getBalance());
    }
}
