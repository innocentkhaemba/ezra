package com.tezza.accounting.messaging;

import com.tezza.events.LoanDisbursed;
import com.tezza.events.Messaging;
import com.tezza.events.PaymentReceived;
import com.tezza.accounting.service.PostingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes loan lifecycle events from the accounting queue and posts the
 * derived journals. {@code @RabbitHandler} dispatches by payload type, which
 * the JSON converter resolves from the message's type header.
 */
@Component
@RabbitListener(queues = Messaging.ACCOUNTING_QUEUE)
@RequiredArgsConstructor
@Slf4j
public class LoanEventConsumer {

    private final PostingService postingService;

    @RabbitHandler
    public void onDisbursed(LoanDisbursed event) {
        log.info("Posting disbursement journal for loan {}", event.loanId());
        postingService.onDisbursement(event);
    }

    @RabbitHandler
    public void onPayment(PaymentReceived event) {
        log.info("Posting payment journal for loan {}", event.loanId());
        postingService.onPayment(event);
    }
}
