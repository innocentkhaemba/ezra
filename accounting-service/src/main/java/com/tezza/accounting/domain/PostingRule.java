package com.tezza.accounting.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Maps an event type to the debit and credit GL accounts for simple postings. */
@Entity
@Table(name = "posting_rule")
@Getter
@Setter
@NoArgsConstructor
public class PostingRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_type", nullable = false, unique = true)
    private String eventType;

    @Column(name = "dr_code", nullable = false)
    private String drCode;

    @Column(name = "cr_code", nullable = false)
    private String crCode;
}
