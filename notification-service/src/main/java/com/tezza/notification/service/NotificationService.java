package com.tezza.notification.service;

import com.tezza.notification.domain.NotificationLog;
import com.tezza.notification.repo.NotificationLogRepository;
import com.tezza.notification.sms.SmsSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationLogRepository repo;
    private final SmsSender smsSender;

    /** Sends one SMS per event id; repeated events are ignored (idempotent). */
    @Transactional
    public void send(String eventId, String msisdn, String message) {
        if (repo.existsByEventId(eventId)) {
            return;
        }
        smsSender.send(msisdn, message);
        repo.save(new NotificationLog(eventId, msisdn, message, "SENT"));
    }
}
