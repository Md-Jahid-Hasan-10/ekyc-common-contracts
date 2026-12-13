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
 *   ├─ NID_VERIFICATION  the customer photographs their national ID
 *   ├─ EMAIL_OTP         if enabled
 *   ├─ BRANCH_DETAILS    mandatory; mode per tenant
 *   └─ E_SIGNATURE       if enabled (stub in V1)
 * </pre>
 *
 * <p><strong>The order of this enum is NOT the journey's order.</strong> The journey's order
 * comes from the tenant's configuration — the {@code position} of each
 * {@code module_config} row — and the platform's own default journey is:
 *
 * <pre>
 * 1  PHONE_OTP
 * 2  BRANCH_DETAILS
 * 3  NID_VERIFICATION
 * 4  FACE_VERIFICATION
 * 5  CUSTOMER_INFORMATION
 * 6  ACCOUNT_TYPE
 * 7  ACCOUNT_INFORMATION
 * 8  NOMINEE_INFORMATION
 * 9  SERVICE_ENROLLMENT
 * </pre>
 *
 * <p>The enum's order is only the order the PRD lists the steps in, and it is kept stable
 * because the enum's ORDINAL is not used for anything — a step type is a NAME in the
 * session rows and in the bank's webhook payload, never a number. Reordering this enum
 * would therefore change nothing observable; changing the ORDER a tenant's journey runs in
 * is a change to the tenant's configuration.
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

    /**
     * The customer photographs their national identity document.
     *
     * <p><strong>THIS IS THE NID PHOTO STEP, AND IT IS NOT THE SAME AS
     * {@code ID_VERIFICATION}.</strong> {@code ID_VERIFICATION} is the guided capture of a
     * document followed by OCR and the customer correcting what was read — it is the
     * document's <em>contents</em>. {@code NID_VERIFICATION} is the customer showing the
     * camera their national ID so the bank can confirm the person is who the document
     * says they are — it is the document's <em>presence</em>.
     *
     * <p>Both are real steps in the platform and a tenant may enable either, both, or
     * neither. The demo journey enables this one because a browser-based demonstration
     * must be finishable end to end.
     */
    NID_VERIFICATION,

    /**
     * The customer takes a selfie, and the platform compares it with the face on their
     * identity card.
     *
     * <p><strong>WHY THIS IS NOT {@code FACE_MATCH}.</strong> The PRD's {@code FACE_MATCH}
     * requires {@code LIVENESS} — a liveness check, which is a proof that the person in
     * front of the camera is a person and not a photograph of one. This step is the
     * selfie itself, and it sits directly after the identity card: the customer has
     * photographed the card, and now they photograph themselves, so the two can be
     * compared.
     *
     * <p><strong>AND WHY IT IS OPTIONAL FOR A TENANT.</strong> A tenant that has no
     * facial comparison — or that has no face on its cards — switches it off, and the
     * journey carries on without it. The step is enabled by default.
     */
    FACE_VERIFICATION,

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
    BRANCH_DETAILS,

    /**
     * The customer's own particulars — name, parents, date of birth, address.
     *
     * <p><strong>THE FIRST OF THE FIVE ACCOUNT-OPENING STEPS.</strong> It sits immediately
     * after the identity check, because everything it asks for is either read off the
     * identity document or typed by the customer, and the document's contents are the
     * prefill.
     */
    CUSTOMER_INFORMATION,

    /**
     * Which kind of account the customer is opening.
     *
     * <p>The account type drives what the rest of the journey asks for — a student
     * account and a current account are not the same product — so it is asked before the
     * money and the service choices rather than after them.
     */
    ACCOUNT_TYPE,

    /**
     * The money side of the account — currency, opening deposit, how it is operated, how
     * statements are delivered, whether SMS alerts are on.
     */
    ACCOUNT_INFORMATION,

    /**
     * The people the customer nominates to inherit the balance.
     *
     * <p><strong>A LIST, NOT A SINGLE PERSON.</strong> A nomination is one or more people,
     * and their shares must add up to the whole. A nominee who is under eighteen needs a
     * guardian named for them.
     */
    NOMINEE_INFORMATION,

    /**
     * The services the customer wants on the account, and their acceptance of the terms.
     */
    SERVICE_ENROLLMENT
}
