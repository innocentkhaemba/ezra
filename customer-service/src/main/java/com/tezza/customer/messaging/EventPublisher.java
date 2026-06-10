package com.tezza.customer.messaging;

import com.tezza.events.Messaging;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    /** Publishes an event to the shared topic exchange under the given routing key. */
    public void publish(String routingKey, Object event) {
        rabbitTemplate.convertAndSend(Messaging.EXCHANGE, routingKey, event);
    }
}
