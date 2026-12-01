package com.ekyc.contracts.domain;

/**
 * How risky a case is.
 *
 * <p>The risk engine scores every application and the score maps to a grade. The grade
 * drives what happens next — most importantly, it decides whether a case goes to a human at
 * all.
 *
 * <p><strong>The value set is contract.</strong> The grade is written into the audit trail
 * and into the bank's webhook payload.
 */
public enum RiskGrade {

    /** Low risk. The case may be auto-decided, subject to the tenant's configuration. */
    LOW,

    /** Medium risk. */
    MEDIUM,

    /** High risk. Routed to a human for manual review regardless of the auto-decision rules. */
    HIGH
}
