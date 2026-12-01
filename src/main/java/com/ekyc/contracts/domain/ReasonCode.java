package com.ekyc.contracts.domain;

/**
 * Why a check, a step or a review came out the way it did.
 *
 * <p><strong>Reason codes are stable identifiers that the bank stores in its own systems.</strong>
 * PRD §16.6: *"Changing one is a versioned, breaking change and requires a migration
 * notice."* So:
 *
 * <ul>
 *   <li>The enum <strong>name</strong> may be renamed — that is a source-level change only.</li>
 *   <li>The <strong>code string</strong> may not. It is what the bank has written into its
 *       own database, and it is what its dashboards and regulatory reports group by.</li>
 * </ul>
 *
 * <p>Canonical source: PRD §16.6, plus {@code OTP_EXPIRED} — see the class javadoc note
 * below and decision <strong>D35</strong> in MASTER.md.
 *
 * <p><strong>Reason codes are internal.</strong> PRD §15: internal thresholds, scores and
 * reviewer comments are never sent to the end user, and the customer notification template
 * is sanitised (scenario #12). A reason code may appear in the bank's webhook payload; it
 * must never appear in a customer-facing SMS or email.
 */
public enum ReasonCode {

    // --- Identity document ---------------------------------------------------
    /** The NID on the document does not match the NID the customer supplied. */
    NID_MISMATCH("NID_MISMATCH"),

    /** The customer's NID could not be found in the registry. */
    NID_NOT_FOUND("NID_NOT_FOUND"),

    /** The document image failed the quality gate — too blurry, too dark, cropped. */
    DOCUMENT_QUALITY_FAILED("DOCUMENT_QUALITY_FAILED"),

    /** OCR could not read the document confidently enough to trust the extracted fields. */
    OCR_LOW_CONFIDENCE("OCR_LOW_CONFIDENCE"),

    /** The face in the selfie did not match the face in the document. */
    FACE_MATCH_BELOW_THRESHOLD("FACE_MATCH_BELOW_THRESHOLD"),

    /** Extracted fields disagreed with each other or with the document. */
    INCONSISTENT_DATA("INCONSISTENT_DATA"),

    /** The customer corrected a critical field during the review-and-correct step. */
    CRITICAL_FIELD_CORRECTED("CRITICAL_FIELD_CORRECTED"),

    // --- Liveness ------------------------------------------------------------
    /** The liveness check failed — the subject did not pass the liveness test. */
    LIVENESS_FAILED("LIVENESS_FAILED"),

    /** The liveness check detected a spoofing attempt — a printed photo, a replayed video. */
    LIVENESS_SPOOF_DETECTED("LIVENESS_SPOOF_DETECTED"),

    // --- Screening -----------------------------------------------------------
    /** A politically-exposed person match was returned by the screening provider. */
    PEP_HIT("PEP_HIT"),

    /** A sanctions match was returned by the screening provider. */
    SANCTIONS_HIT("SANCTIONS_HIT"),

    /** The risk score exceeded the threshold, so a human must look at this one. */
    HIGH_RISK_MANUAL_REVIEW("HIGH_RISK_MANUAL_REVIEW"),

    /** The risk score exceeded the configured threshold. */
    RISK_THRESHOLD_EXCEEDED("RISK_THRESHOLD_EXCEEDED"),

    /** This identity is already known to the bank — a duplicate application. */
    DUPLICATE_ID("DUPLICATE_ID"),

    // --- Journey and session -------------------------------------------------
    /** The customer did not give consent. */
    CONSENT_WITHHELD("CONSENT_WITHHELD"),

    /** The session expired before the customer finished. */
    SESSION_EXPIRED("SESSION_EXPIRED"),

    /** The step was retried more times than the tenant's limit allows. */
    STEP_RETRY_LIMIT_EXCEEDED("STEP_RETRY_LIMIT_EXCEEDED"),

    /** The OTP expired before it was entered. Task 8.3 sets a 5-minute TTL. */
    OTP_EXPIRED("OTP_EXPIRED");

    private final String code;

    ReasonCode(String code) {
        this.code = code;
    }

    /**
     * The stable code string the bank stores.
     *
     * <p>Never change this. It is the bank's data, not ours. See the class javadoc.
     */
    public String code() {
        return code;
    }

    /**
     * Looks a code up by its stable string.
     *
     * <p>This is how an inbound webhook payload or a stored bank record is turned back into
     * a constant. Returns {@code null} for an unknown code rather than throwing, because an
     * unrecognised code in a payload from a future version must not crash the consumer.
     */
    public static ReasonCode fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ReasonCode reasonCode : values()) {
            if (reasonCode.code.equals(code)) {
                return reasonCode;
            }
        }
        return null;
    }
}
