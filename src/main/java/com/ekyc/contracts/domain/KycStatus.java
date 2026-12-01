package com.ekyc.contracts.domain;

/**
 * The unified status the bank sees.
 *
 * <p>This is the status of a whole KYC attempt, whether that attempt is still a live session
 * or has become a submitted application. The bank never sees the internal entity split —
 * {@code GET /api/v1/kyc-records} returns one row per attempt with a single status from this
 * enum.
 *
 * <p>Canonical source: PRD §13.2.
 *
 * <pre>
 * IN_PROGRESS
 *   ├─► FAILED          a step definitively failed
 *   ├─► ABANDONED       customer stopped, or session expired
 *   └─► PENDING_MAKER   submitted
 *         └─► PENDING_CHECKER
 *               └─► ACCEPTED | REJECTED
 * </pre>
 *
 * <p><strong>{@code FAILED}, {@code ABANDONED} and {@code REJECTED} are three different
 * facts</strong>, and a consumer that collapses them loses the distinction:
 *
 * <ul>
 *   <li>{@code FAILED} — a pre-review step definitively failed. Nothing was ever submitted.
 *       Usually our fault: the document was unreadable, the OCR was too weak.</li>
 *   <li>{@code ABANDONED} — the customer stopped, or the session expired. They may come back.
 *       Their phone is bound to the session; a resume link still works.</li>
 *   <li>{@code REJECTED} — <strong>a human made a decision.</strong> A maker and a checker
 *       both looked at it and said no.</li>
 * </ul>
 *
 * <p>Only {@code REJECTED} and {@code ACCEPTED} are human verdicts. Neither {@code FAILED}
 * nor {@code ABANDONED} is a decision about the customer — they are the absence of one. A
 * report that counts "rejections" and includes {@code FAILED} is counting our failures and
 * our lost customers as rejections of the customer, which is materially wrong for a bank
 * facing a regulator.
 *
 * <p><strong>The value set is contract.</strong> The bank stores this value.
 */
public enum KycStatus {

    /** The journey is still running. The customer has not submitted yet. */
    IN_PROGRESS,

    /** A step definitively failed before submission. Nothing was ever reviewed. */
    FAILED,

    /** The customer stopped, or the session expired. Resumable — not a decision. */
    ABANDONED,

    /** Submitted and waiting for a maker to review it. */
    PENDING_MAKER,

    /** A maker approved it; waiting for a checker. The second pair of eyes. */
    PENDING_CHECKER,

    /** Accepted. A human decision, reached through the bank's review model. */
    ACCEPTED,

    /** Rejected. A human decision, reached through the bank's review model. */
    REJECTED
}
