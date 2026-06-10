package com.tezza.notification.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Stub SMS provider for v1 — logs the message instead of calling a real gateway.
 * Swap this implementation for an Africa's Talking / Twilio client later.
 */
@Component
@Slf4j
public class SmsSender {

    public void send(String msisdn, String message) {
        log.info("SMS -> {}: {}", msisdn, message);
    }
}
