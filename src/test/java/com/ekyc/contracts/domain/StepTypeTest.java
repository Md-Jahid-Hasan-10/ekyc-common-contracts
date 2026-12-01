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
    @DisplayName("has exactly the 9 canonical step types, in the PRD journey order")
    void hasTheExactValueSet() {
        assertEquals(
                List.of(StepType.PHONE_OTP, StepType.ID_VERIFICATION, StepType.LIVENESS,
                        StepType.FACE_MATCH, StepType.QUESTIONNAIRE, StepType.PROOF_OF_ADDRESS,
                        StepType.E_SIGNATURE, StepType.EMAIL_OTP, StepType.BRANCH_DETAILS),
                Arrays.asList(StepType.values()),
                "canonical source: PRD 5.1 and 5.2. Note plan.md lists a different order "
                        + "(BRANCH_DETAILS and E_SIGNATURE before EMAIL_OTP); the PRD wins. "
                        + "See decision D36.");
    }

    @Test
    @DisplayName("has exactly 9 values")
    void hasNineValues() {
        assertEquals(9, StepType.values().length);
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
}
