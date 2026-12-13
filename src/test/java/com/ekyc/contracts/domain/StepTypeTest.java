package com.ekyc.contracts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The value set of {@link StepType} is contract.
 *
 * <p>The step registry is keyed on it, the frontend renders one component per value, and the
 * session rows record which steps were completed.
 */
class StepTypeTest {

    @Test
    @DisplayName("has exactly the 16 canonical step types")
    void hasTheExactValueSet() {
        assertEquals(
                List.of(StepType.PHONE_OTP, StepType.ID_VERIFICATION, StepType.LIVENESS,
                        StepType.FACE_MATCH, StepType.QUESTIONNAIRE, StepType.NID_VERIFICATION,
                        StepType.FACE_VERIFICATION,
                        StepType.PROOF_OF_ADDRESS, StepType.E_SIGNATURE, StepType.EMAIL_OTP,
                        StepType.BRANCH_DETAILS, StepType.CUSTOMER_INFORMATION,
                        StepType.ACCOUNT_TYPE, StepType.ACCOUNT_INFORMATION,
                        StepType.NOMINEE_INFORMATION, StepType.SERVICE_ENROLLMENT),
                Arrays.asList(StepType.values()),
                "canonical source: PRD 5.1 and 5.2 for the first ten. The five "
                        + "account-opening steps were added for the nine-step journey "
                        + "(11 Dec 2026) and are appended. FACE_VERIFICATION was added "
                        + "(13 Dec 2026) beside NID_VERIFICATION, which is where the PRD "
                        + "lists it — so the ORDINAL of every value after it shifted by "
                        + "one. That is safe: a step type is a NAME on the wire, never a "
                        + "number.");
    }

    @Test
    @DisplayName("has exactly 16 values")
    void hasSixteenValues() {
        assertEquals(16, StepType.values().length);
    }

    @Test
    @DisplayName("the five account-opening steps are present")
    void accountOpeningStepsArePresent() {
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.CUSTOMER_INFORMATION));
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.ACCOUNT_TYPE));
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.ACCOUNT_INFORMATION));
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.NOMINEE_INFORMATION));
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.SERVICE_ENROLLMENT),
                "the nine-step journey is PHONE_OTP, BRANCH_DETAILS, NID_VERIFICATION, "
                        + "CUSTOMER_INFORMATION, ACCOUNT_TYPE, ACCOUNT_INFORMATION, "
                        + "NOMINEE_INFORMATION, SERVICE_ENROLLMENT, QUESTIONNAIRE");
    }

    @Test
    @DisplayName("NID_VERIFICATION is present — the customer photographs their national ID")
    void nidVerificationIsPresent() {
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.NID_VERIFICATION),
                "NID_VERIFICATION is the national-ID photo step. It is NOT the same as "
                        + "ID_VERIFICATION, which is the guided capture whose OCR output "
                        + "the customer corrects.");
    }

    @Test
    @DisplayName("PHONE_OTP is the first step — it is always first and not disableable")
    void phoneOtpIsFirst() {
        assertEquals(StepType.PHONE_OTP, StepType.values()[0],
                "PRD 5.2: PHONE_OTP requires nothing, is always first, is mandatory, and is "
                        + "not disableable. The phone becomes the resume credential.");
    }

    @Test
    @DisplayName("BRANCH_DETAILS is present — it is mandatory for every application")
    void branchDetailsIsPresent() {
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.BRANCH_DETAILS),
                "PRD 5.2: BRANCH_DETAILS is mandatory for every application");
    }

    @Test
    @DisplayName("the V1 stubs are still in the enum")
    void stubsAreInTheEnum() {
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.PROOF_OF_ADDRESS));
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.E_SIGNATURE),
                "both are stubs in V1, but the config version can reference them and the "
                        + "registry must be able to key on them");
    }

    @Test
    @DisplayName("EMAIL_OTP is present — the customer supplies a phone AND an email")
    void emailOtpIsPresent() {
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.EMAIL_OTP),
                "decision D27: the customer gives both a phone and an email during the "
                        + "journey, and only a verified contact is deliverable");
    }

    @Test
    @DisplayName("FACE_VERIFICATION is present — the customer photographs their own face")
    void faceVerificationIsPresent() {
        assertTrue(Arrays.asList(StepType.values()).contains(StepType.FACE_VERIFICATION),
                "FACE_VERIFICATION is the selfie step. It is NOT the same as FACE_MATCH, "
                        + "which is the comparison itself and requires LIVENESS.");
    }
}
