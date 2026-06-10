package com.tezza.events;

/**
 * RabbitMQ topology shared by producers and consumers.
 *
 * <p>A single durable topic exchange ({@link #EXCHANGE}) receives every event;
 * the routing key is the event name. Each consuming service binds its own
 * durable queue to the routing keys it cares about, so one event can fan out
 * to several services independently.
 */
public final class Messaging {

    private Messaging() {}

    /** Topic exchange every event is published to. */
    public static final String EXCHANGE = "tezza.events";

    // Routing keys (one per event type)
    public static final String CUSTOMER_REGISTERED = "customer.registered";
    public static final String LOAN_BOOKED = "loan.booked";
    public static final String LOAN_DISBURSED = "loan.disbursed";
    public static final String PAYMENT_RECEIVED = "loan.payment.received";
    public static final String LOAN_CLEARED = "loan.cleared";
    public static final String LOAN_DECLINED = "loan.declined";

    // Per-service durable queues
    public static final String ACCOUNTING_QUEUE = "q.accounting";
    public static final String NOTIFICATION_QUEUE = "q.notification";
}
