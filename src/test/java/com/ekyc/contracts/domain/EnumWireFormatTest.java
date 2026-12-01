package com.ekyc.contracts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The enums travel to the bank as their exact name strings.
 *
 * <p>Not as an index, not as a lowercase variant, not as a number. The string the bank
 * stores must be the string we produce, on every version, forever.
 */
class EnumWireFormatTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @Test
    @DisplayName("KycStatus serialises as its exact name")
    void kycStatusSerialisesAsItsName() throws Exception {
        assertEquals("\"PENDING_CHECKER\"", MAPPER.writeValueAsString(KycStatus.PENDING_CHECKER));
    }

    @Test
    @DisplayName("StepType serialises as its exact name")
    void stepTypeSerialisesAsItsName() throws Exception {
        assertEquals("\"ID_VERIFICATION\"", MAPPER.writeValueAsString(StepType.ID_VERIFICATION));
    }

    @Test
    @DisplayName("ReasonCode serialises as its stable code string")
    void reasonCodeSerialisesAsItsCode() throws Exception {
        assertEquals("\"PEP_HIT\"", MAPPER.writeValueAsString(ReasonCode.PEP_HIT));
    }

    @Test
    @DisplayName("the review, risk and branch enums serialise as their exact names")
    void theOtherEnumsSerialiseAsTheirNames() throws Exception {
        assertEquals("\"MAKER_CHECKER_BRANCH\"", MAPPER.writeValueAsString(ReviewModel.MAKER_CHECKER_BRANCH));
        assertEquals("\"CUSTOMER_SELECT_WITHIN_SHORTLIST\"",
                MAPPER.writeValueAsString(BranchSelectionMode.CUSTOMER_SELECT_WITHIN_SHORTLIST));
        assertEquals("\"TENANT_ADMIN\"", MAPPER.writeValueAsString(ReviewRole.TENANT_ADMIN));
        assertEquals("\"PLATFORM_ADMIN\"", MAPPER.writeValueAsString(ReviewRole.PLATFORM_ADMIN));
        assertEquals("\"HUMAN\"", MAPPER.writeValueAsString(DecisionSource.HUMAN));
        assertEquals("\"MEDIUM\"", MAPPER.writeValueAsString(RiskGrade.MEDIUM));
    }

    @Test
    @DisplayName("a KycStatus round-trips from its name")
    void kycStatusRoundTripsFromItsName() throws Exception {
        KycStatus back = MAPPER.readValue("\"REJECTED\"", KycStatus.class);

        assertEquals(KycStatus.REJECTED, back);
    }

    @Test
    @DisplayName("a StepType round-trips from its name")
    void stepTypeRoundTripsFromItsName() throws Exception {
        StepType back = MAPPER.readValue("\"EMAIL_OTP\"", StepType.class);

        assertEquals(StepType.EMAIL_OTP, back);
    }

    @Test
    @DisplayName("an unknown enum value fails loudly rather than silently defaulting")
    void unknownEnumValueFailsLoudly() {
        // A value from a future version must not be silently coerced into a known one.
        // Failing here is the correct behaviour: the consumer decides what to do.
        org.junit.jupiter.api.Assertions.assertThrows(
                com.fasterxml.jackson.databind.exc.InvalidFormatException.class,
                () -> MAPPER.readValue("\"A_STEP_FROM_THE_FUTURE\"", StepType.class));
    }
}
