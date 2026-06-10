package com.tezza.accounting.messaging;

import com.tezza.events.Messaging;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the accounting queue and binds it to the routing keys this service
 * reacts to (disbursement and payment). The queue is durable, so events are
 * retained for accounting even if it restarts.
 */
@Configuration
public class RabbitConfig {

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(Messaging.EXCHANGE, true, false);
    }

    @Bean
    Queue accountingQueue() {
        return QueueBuilder.durable(Messaging.ACCOUNTING_QUEUE).build();
    }

    @Bean
    Binding bindDisbursed(Queue accountingQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(accountingQueue).to(eventsExchange).with(Messaging.LOAN_DISBURSED);
    }

    @Bean
    Binding bindPayment(Queue accountingQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(accountingQueue).to(eventsExchange).with(Messaging.PAYMENT_RECEIVED);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
