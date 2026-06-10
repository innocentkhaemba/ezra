package com.tezza.notification.messaging;

import com.tezza.events.Messaging;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the notification queue and binds it to every event that produces an
 * SMS: registration, booking, disbursement, payment and clearing.
 */
@Configuration
public class RabbitConfig {

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(Messaging.EXCHANGE, true, false);
    }

    @Bean
    Queue notificationQueue() {
        return QueueBuilder.durable(Messaging.NOTIFICATION_QUEUE).build();
    }

    @Bean
    Declarables notificationBindings(Queue notificationQueue, TopicExchange eventsExchange) {
        String[] keys = {
                Messaging.CUSTOMER_REGISTERED,
                Messaging.LOAN_BOOKED,
                Messaging.LOAN_DISBURSED,
                Messaging.PAYMENT_RECEIVED,
                Messaging.LOAN_CLEARED,
                Messaging.LOAN_DECLINED
        };
        Declarable[] bindings = new Declarable[keys.length];
        for (int i = 0; i < keys.length; i++) {
            bindings[i] = BindingBuilder.bind(notificationQueue).to(eventsExchange).with(keys[i]);
        }
        return new Declarables(bindings);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
