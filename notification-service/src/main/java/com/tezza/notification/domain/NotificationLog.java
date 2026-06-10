package com.tezza.notification.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "notification_log")
@Getter
@Setter
@NoArgsConstructor
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private String msisdn;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private String channel = "SMS";

    @Column(nullable = false)
    private String status;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt = Instant.now();

    public NotificationLog(String eventId, String msisdn, String message, String status) {
        this.eventId = eventId;
        this.msisdn = msisdn;
        this.message = message;
        this.status = status;
    }
}
