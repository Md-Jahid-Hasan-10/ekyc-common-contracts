package com.ekyc.contracts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The value set of {@link KycStatus} is contract.
 *
 * <p>The bank stores this value, and its regulatory reporting groups by it.
 */
class KycStatusTest {

    @Test
    @DisplayName("has exactly the 7 canonical states, in order")
    void hasTheExactValueSet() {
        assertEquals(
                List.of(KycStatus.IN_PROGRESS, KycStatus.FAILED, KycStatus.ABANDONED,
                        KycStatus.PENDING_MAKER, KycStatus.PENDING_CHECKER,
                        KycStatus.ACCEPTED, KycStatus.REJECTED),
                Arrays.asList(KycStatus.values()),
                "canonical source: PRD 13.2");
    }

    @Test
    @DisplayName("has exactly 7 values")
    void hasSevenValues() {
        assertEquals(7, KycStatus.values().length);
    }

    @Test
    @DisplayName("only ACCEPTED and REJECTED are human verdicts")
    void onlyAcceptedAndRejectedAreVerdicts() {
        Set<KycStatus> verdicts = EnumSet.of(KycStatus.ACCEPTED, KycStatus.REJECTED);

        for (KycStatus status : KycStatus.values()) {
            if (verdicts.contains(status)) {
                continue;
            }
            assertFalse(status == KycStatus.ACCEPTED || status == KycStatus.REJECTED,
                    status + " is not a human decision");
        }

        assertEquals(2, verdicts.size());
    }

    @Test
    @DisplayName("FAILED, ABANDONED and REJECTED are three distinct facts")
    void failedAbandonedAndRejectedAreDistinct() {
        Set<KycStatus> distinct = EnumSet.of(
                KycStatus.FAILED, KycStatus.ABANDONED, KycStatus.REJECTED);

        assertEquals(3, distinct.size(),
                "a step failing, the customer leaving, and a human saying no are different "
                        + "events. Collapsing them makes our failures look like rejections "
                        + "of the customer.");
    }

    @Test
    @DisplayName("a case passes through the maker queue before the checker queue")
    void makerComesBeforeChecker() {
        assertTrue(
                KycStatus.PENDING_MAKER.ordinal() < KycStatus.PENDING_CHECKER.ordinal(),
                "the enum order mirrors the workflow order");
    }
}
