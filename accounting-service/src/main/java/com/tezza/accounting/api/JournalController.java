package com.tezza.accounting.api;

import com.tezza.accounting.api.dto.JournalDtos.*;
import com.tezza.accounting.domain.Journal;
import com.tezza.accounting.repo.JournalRepository;
import com.tezza.accounting.service.AccountingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/journals")
@RequiredArgsConstructor
public class JournalController {

    private final AccountingService accounting;
    private final JournalRepository journalRepo;

    @GetMapping
    public List<Response> list() {
        return journalRepo.findAll().stream().map(JournalController::toResponse).toList();
    }

    @GetMapping("/{id}")
    public Response get(@PathVariable Long id) {
        Journal j = journalRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No journal " + id));
        return toResponse(j);
    }

    /** Manually post a balanced journal (e.g. corrections / opening balances). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Response create(@Valid @RequestBody CreateRequest req) {
        Journal j = new Journal();
        j.setReference(req.reference());
        j.setDescription(req.description());
        req.entries().forEach(e -> j.addEntry(e.accountCode(), e.direction(), e.amount()));
        return toResponse(accounting.post(j));
    }

    static Response toResponse(Journal j) {
        List<EntryResponse> entries = j.getEntries().stream()
                .map(e -> new EntryResponse(e.getAccountCode(), e.getDirection(), e.getAmount()))
                .toList();
        return new Response(j.getId(), j.getReference(), j.getDescription(),
                j.getSourceEvent(), j.getPostedAt(), entries);
    }
}
