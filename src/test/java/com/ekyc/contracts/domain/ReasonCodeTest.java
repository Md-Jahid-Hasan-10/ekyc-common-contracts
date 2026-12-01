package com.ekyc.contracts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The reason-code set is a published, bank-facing contract.
 *
 * <p>PRD §16.6: *"Reason codes are stable identifiers stored in the bank's own systems.
 * Changing one is a versioned, breaking change and requires a migration notice."*
 */
class ReasonCodeTest {

    @Test
    @DisplayName("has exactly 18 codes")
    void hasEighteenCodes() {
        assertEquals(18, ReasonCode.values().length,
                "the count is asserted by plan.md, task-breakdown-v2.md and MASTER.md task 2.5");
    }

    @Test
    @DisplayName("every code string is unique")
    void everyCodeStringIsUnique() {
        Set<String> codes = new HashSet<>();
        for (ReasonCode reasonCode : ReasonCode.values()) {
            assertTrue(codes.add(reasonCode.code()),
                    "duplicate code string: " + reasonCode.code());
        }
        assertEquals(18, codes.size());
    }

    @Test
    @DisplayName("every enum name matches its code string")
    void everyNameMatchesItsCode() {
        for (ReasonCode reasonCode : ReasonCode.values()) {
            assertEquals(reasonCode.name(), reasonCode.code(),
                    "the enum name and the published code string are the same today. The NAME "
                            + "may be renamed later; the CODE STRING may not.");
        }
    }

    @Test
    @DisplayName("contains every code the PRD lists in section 16.6")
    void containsThePrdCodes() {
        // PRD 16.6 lists these verbatim.
        List<String> prdCodes = List.of(
                "NID_MISMATCH",
                "NID_NOT_FOUND",
                "DOCUMENT_QUALITY_FAILED",
                "OCR_LOW_CONFIDENCE",
                "FACE_MATCH_BELOW_THRESHOLD",
                "LIVENESS_FAILED",
                "LIVENESS_SPOOF_DETECTED",
                "PEP_HIT",
                "SANCTIONS_HIT",
                "HIGH_RISK_MANUAL_REVIEW",
                "RISK_THRESHOLD_EXCEEDED",
                "DUPLICATE_ID",
                "INCONSISTENT_DATA",
                "CRITICAL_FIELD_CORRECTED",
                "CONSENT_WITHHELD",
                "SESSION_EXPIRED",
                "STEP_RETRY_LIMIT_EXCEEDED");

        for (String code : prdCodes) {
            assertNotNull(ReasonCode.fromCode(code),
                    "PRD 16.6 code is missing from the enum: " + code);
        }
    }

    @Test
    @DisplayName("contains OTP_EXPIRED — the 18th code, for the OTP TTL in task 8.3")
    void containsOtpExpired() {
        assertNotNull(ReasonCode.fromCode("OTP_EXPIRED"),
                "task 8.3 defines a 5-minute OTP TTL. An expired OTP is a real, reachable "
                        + "outcome and it needs a code the bank can store.");
    }

    @Test
    @DisplayName("the 18 codes are exactly the PRD's 17 plus OTP_EXPIRED")
    void theSetIsThePrdSetPlusOtpExpired() {
        Set<String> expected = new HashSet<>(List.of(
                "NID_MISMATCH",
                "NID_NOT_FOUND",
                "DOCUMENT_QUALITY_FAILED",
                "OCR_LOW_CONFIDENCE",
                "FACE_MATCH_BELOW_THRESHOLD",
                "LIVENESS_FAILED",
                "LIVENESS_SPOOF_DETECTED",
                "PEP_HIT",
                "SANCTIONS_HIT",
                "HIGH_RISK_MANUAL_REVIEW",
                "RISK_THRESHOLD_EXCEEDED",
                "DUPLICATE_ID",
                "INCONSISTENT_DATA",
                "CRITICAL_FIELD_CORRECTED",
                "CONSENT_WITHHELD",
                "SESSION_EXPIRED",
                "STEP_RETRY_LIMIT_EXCEEDED",
                "OTP_EXPIRED"));

        Set<String> actual = new HashSet<>();
        Arrays.stream(ReasonCode.values()).forEach(r -> actual.add(r.code()));

        assertEquals(expected, actual,
                "the set is the PRD's 17 codes verbatim plus OTP_EXPIRED. Any other change to "
                        + "this set is a breaking change for the bank. See decision D35.");
    }

    @Test
    @DisplayName("fromCode returns null for an unknown code rather than throwing")
    void fromCodeReturnsNullForUnknownCode() {
        assertNull(ReasonCode.fromCode("A_CODE_FROM_A_FUTURE_VERSION"));
        assertNull(ReasonCode.fromCode(null));
        assertNull(ReasonCode.fromCode(""));
    }

    @Test
    @DisplayName("fromCode is case-sensitive — the code string is exact")
    void fromCodeIsCaseSensitive() {
        assertNotNull(ReasonCode.fromCode("PEP_HIT"));
        assertNull(ReasonCode.fromCode("pep_hit"));
        assertNull(ReasonCode.fromCode("Pep_Hit"));
    }
}
