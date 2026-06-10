package com.tezza.notification.messaging;

import com.tezza.events.*;
import com.tezza.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes lifecycle events from the notification queue and sends one SMS per
 * event. {@code @RabbitHandler} dispatches by payload type (resolved from the
 * message's type header by the JSON converter).
 */
@Component
@RabbitListener(queues = Messaging.NOTIFICATION_QUEUE)
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationService notifications;

    @RabbitHandler
    public void onRegistered(CustomerRegistered e) {
        notifications.send(e.eventId(), e.msisdn(),
                "Welcome " + e.fullName() + "! Your Tezza account is now active.");
    }

    @RabbitHandler
    public void onBooked(LoanBooked e) {
        notifications.send(e.eventId(), e.msisdn(),
                "Your loan #" + e.loanId() + " for " + e.currency() + " " + e.principal()
                        + " has been booked.");
    }

    @RabbitHandler
    public void onDisbursed(LoanDisbursed e) {
        notifications.send(e.eventId(), e.msisdn(),
                e.currency() + " " + e.amount() + " has been disbursed for loan #" + e.loanId() + ".");
    }

    @RabbitHandler
    public void onPayment(PaymentReceived e) {
        notifications.send(e.eventId(), e.msisdn(),
                "Payment of " + e.currency() + " " + e.amount()
                        + " received for loan #" + e.loanId() + ". Thank you.");
    }

    @RabbitHandler
    public void onCleared(LoanCleared e) {
        notifications.send(e.eventId(), e.msisdn(),
                "Congratulations! Loan #" + e.loanId() + " is fully paid and cleared.");
    }

    @RabbitHandler
    public void onDeclined(LoanDeclined e) {
        notifications.send(e.eventId(), e.msisdn(),
                "Sorry, your loan application for " + e.currency() + " " + e.principal()
                        + " was not approved: " + e.reason());
    }
}
