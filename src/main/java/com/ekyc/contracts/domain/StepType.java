package com.ekyc.contracts.domain;

/**
 * The vocabulary of the customer journey.
 *
 * <p>This enum is the shared language of the whole customer-facing product:
 *
 * <ul>
 *   <li>the <strong>step registry</strong> (task 8.2) is keyed on it;</li>
 *   <li>the <strong>frontend</strong> renders one component per value;</li>
 *   <li>the <strong>session</strong> records which steps were completed;</li>
 *   <li>the <strong>config version</strong> (task 2.8) declares which are enabled and in
 *       what order.</li>
 * </ul>
 *
 * <p>Canonical source: PRD §5.1 and §5.2, in that order.
 *
 * <pre>
 * Step 1  PHONE_OTP  (mandatory, always first, not disableable)
 *   ├─ ID_VERIFICATION   guided capture → OCR → customer reviews/edits fields
 *   ├─ LIVENESS
 *   ├─ FACE_MATCH        requires LIVENESS and ID_VERIFICATION
 *   ├─ QUESTIONNAIRE     if enabled
 *   ├─ EMAIL_OTP         if enabled
 *   ├─ BRANCH_DETAILS    mandatory; mode per tenant
 *   └─ E_SIGNATURE       if enabled (stub in V1)
 * </pre>
 *
 * <p><strong>The order of this enum is the canonical journey order.</strong> It is the order
 * the PRD lists the steps in, and it is the order the frontend and the config default to.
 *
 * <p>Note that {@code PROOF_OF_ADDRESS} is a stub in V1 and {@code E_SIGNATURE} is a stub in
 * V1, but both are in the enum because the config version can reference them and the registry
 * must be able to key on them.
 *
 * <p><strong>The value set is contract.</strong> A step type is written into the session
 * rows and into the bank's webhook payload.
 */
public enum StepType {

    /**
     * Verify the customer's mobile number by OTP.
     *
     * <p><strong>Always first, mandatory, and not disableable.</strong> The phone is bound
     * to the session and becomes the resume credential. This is the step that makes the
     * whole journey resumable across a lost link and a shared family handset.
     */
    PHONE_OTP,

    /** Guided document capture → OCR → the customer reviews and corrects the extracted fields. */
    ID_VERIFICATION,

    /** Proof that the customer is physically present and not a photograph of a photograph. */
    LIVENESS,

    /** Match the live face against the face in the document. Requires LIVENESS and ID_VERIFICATION. */
    FACE_MATCH,

    /** Additional questions the bank has configured. Optional. */
    QUESTIONNAIRE,

    /** Proof of address. Stub in V1. */
    PROOF_OF_ADDRESS,

    /** The customer signs. Stub in V1. */
    E_SIGNATURE,

    /**
     * Verify the customer's email address by OTP.
     *
     * <p>Optional module. It exists because the customer supplies <em>both</em> a phone and
     * an email during the journey, and only a <strong>verified</strong> contact is a
     * deliverable address — see decision D27. An email the bank passed at session creation
     * is stored but is not deliverable.
     */
    EMAIL_OTP,

    /** The branch the application is filed under. Mandatory for every application. */
    BRANCH_DETAILS
}
