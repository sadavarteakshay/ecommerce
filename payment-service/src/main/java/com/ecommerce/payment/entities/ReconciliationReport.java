package com.ecommerce.payment.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reconciliation_reports")
public class ReconciliationReport extends BaseEntity {

    private int checked;

    /** PENDING payments that were settled because Stripe already knew the result. */
    private int fixed;

    /** Cases where our record and Stripe disagree and a person must look. */
    private int mismatches;

    /** Payments that could not be checked because Stripe could not be reached. */
    private int errors;

    @Column(columnDefinition = "TEXT")
    private String details;
}
