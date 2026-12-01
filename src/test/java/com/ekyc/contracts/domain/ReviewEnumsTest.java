package com.ekyc.contracts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Coverage for the five review, risk and branch enums from task 2.7.
 *
 * <p>Each value set is contract.
 */
class ReviewEnumsTest {

    @Test
    @DisplayName("ReviewRole has exactly MAKER, CHECKER, TENANT_ADMIN, PLATFORM_ADMIN")
    void reviewRoleHasTheExactValueSet() {
        assertEquals(
                List.of(ReviewRole.MAKER, ReviewRole.CHECKER,
                        ReviewRole.TENANT_ADMIN, ReviewRole.PLATFORM_ADMIN),
                Arrays.asList(ReviewRole.values()));
        assertEquals(4, ReviewRole.values().length);
    }

    @Test
    @DisplayName("DecisionSource has exactly HUMAN")
    void decisionSourceHasTheExactValueSet() {
        assertEquals(List.of(DecisionSource.HUMAN), Arrays.asList(DecisionSource.values()));
        assertEquals(1, DecisionSource.values().length,
                "one value today is the point: four-eyes makes system-only verdicts "
                        + "impossible. Adding a value would be a visible, reviewed change.");
    }

    @Test
    @DisplayName("RiskGrade has exactly LOW, MEDIUM, HIGH")
    void riskGradeHasTheExactValueSet() {
        assertEquals(List.of(RiskGrade.LOW, RiskGrade.MEDIUM, RiskGrade.HIGH),
                Arrays.asList(RiskGrade.values()));
        assertEquals(3, RiskGrade.values().length);
    }

    @Test
    @DisplayName("ReviewModel has exactly SINGLE_LEVEL, MAKER_CHECKER_BANK, MAKER_CHECKER_BRANCH")
    void reviewModelHasTheExactValueSet() {
        assertEquals(
                List.of(ReviewModel.SINGLE_LEVEL, ReviewModel.MAKER_CHECKER_BANK,
                        ReviewModel.MAKER_CHECKER_BRANCH),
                Arrays.asList(ReviewModel.values()),
                "canonical source: PRD 8.1");
        assertEquals(3, ReviewModel.values().length);
    }

    @Test
    @DisplayName("BranchSelectionMode has exactly BANK_FIXED, CUSTOMER_SELECT, CUSTOMER_SELECT_WITHIN_SHORTLIST")
    void branchSelectionModeHasTheExactValueSet() {
        assertEquals(
                List.of(BranchSelectionMode.BANK_FIXED,
                        BranchSelectionMode.CUSTOMER_SELECT,
                        BranchSelectionMode.CUSTOMER_SELECT_WITHIN_SHORTLIST),
                Arrays.asList(BranchSelectionMode.values()));
        assertEquals(3, BranchSelectionMode.values().length);
    }

    @Test
    @DisplayName("RiskGrade orders from least to most risky")
    void riskGradeIsOrdered() {
        assertEquals(RiskGrade.LOW.ordinal(), 0);
        assertEquals(RiskGrade.MEDIUM.ordinal(), 1);
        assertEquals(RiskGrade.HIGH.ordinal(), 2);
    }
}
