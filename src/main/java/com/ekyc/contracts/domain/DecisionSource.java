package com.ekyc.contracts.domain;

/**
 * Who produced a final verdict.
 *
 * <p>Canonical source: PRD §14 — {@code decisionSource} is {@code HUMAN} for any final
 * verdict, because four-eyes makes system-only verdicts impossible.
 *
 * <p><strong>The enum has exactly one value today, and that is the point.</strong> It looks
 * like a placeholder. It is not. The PRD says: *"four-eyes makes system-only verdicts
 * impossible"* — so the value is fixed at {@code HUMAN}, and the enum exists so that:
 *
 * <ul>
 *   <li>the webhook payload has a field to carry it, and the bank can rely on it;</li>
 *   <li>if the platform ever did introduce an automated verdict path, it would have to add a
 *       value here — a visible, breaking change to the contract, reviewed by a human — rather
 *       than quietly emitting a verdict with no source.</li>
 * </ul>
 *
 * <p>The value set is contract.
 */
public enum DecisionSource {

    /**
     * A human decision, reached through the bank's review model.
     *
     * <p>Every final verdict — accepted or rejected — is produced by two distinct people.
     */
    HUMAN
}
