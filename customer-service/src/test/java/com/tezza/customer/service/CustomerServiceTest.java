package com.tezza.customer.service;

import com.tezza.customer.api.dto.CustomerDtos.CreateRequest;
import com.tezza.customer.api.dto.CustomerDtos.UpdateRequest;
import com.tezza.customer.domain.Customer;
import com.tezza.customer.messaging.EventPublisher;
import com.tezza.customer.repo.CustomerRepository;
import com.tezza.events.CustomerRegistered;
import com.tezza.events.Messaging;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock CustomerRepository repo;
    @Mock EventPublisher events;
    @InjectMocks CustomerService service;

    private CreateRequest createReq() {
        return new CreateRequest("Asha Mwangi", "254700111222", "asha@example.com",
                "NID-0001", new BigDecimal("20000"));
    }

    @Test
    void create_persistsCustomerAndPublishesRegisteredEvent() {
        when(repo.existsByMsisdn(any())).thenReturn(false);
        when(repo.existsByNationalId(any())).thenReturn(false);
        when(repo.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        Customer saved = service.create(createReq());

        assertThat(saved.getId()).isEqualTo(1L);
        assertThat(saved.getLoanLimit()).isEqualByComparingTo("20000");
        assertThat(saved.getStatus()).isEqualTo("ACTIVE");

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(events).publish(eq(Messaging.CUSTOMER_REGISTERED), event.capture());
        assertThat(event.getValue()).isInstanceOf(CustomerRegistered.class);
        CustomerRegistered registered = (CustomerRegistered) event.getValue();
        assertThat(registered.customerId()).isEqualTo(1L);
        assertThat(registered.msisdn()).isEqualTo("254700111222");
    }

    @Test
    void create_rejectsDuplicateMsisdn() {
        when(repo.existsByMsisdn("254700111222")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createReq()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("msisdn");

        verify(repo, never()).save(any());
        verifyNoInteractions(events);
    }

    @Test
    void create_rejectsDuplicateNationalId() {
        when(repo.existsByMsisdn(any())).thenReturn(false);
        when(repo.existsByNationalId("NID-0001")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createReq()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nationalId");

        verify(repo, never()).save(any());
        verifyNoInteractions(events);
    }

    @Test
    void update_changesMutableFieldsIncludingLoanLimit() {
        Customer existing = new Customer();
        existing.setId(7L);
        existing.setFullName("Old Name");
        existing.setLoanLimit(new BigDecimal("1000"));
        existing.setStatus("ACTIVE");
        when(repo.findById(7L)).thenReturn(Optional.of(existing));

        Customer updated = service.update(7L,
                new UpdateRequest("New Name", "new@example.com", new BigDecimal("50000"), "SUSPENDED"));

        assertThat(updated.getFullName()).isEqualTo("New Name");
        assertThat(updated.getLoanLimit()).isEqualByComparingTo("50000");
        assertThat(updated.getStatus()).isEqualTo("SUSPENDED");
    }

    @Test
    void findById_throwsWhenMissing() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");
    }
}
