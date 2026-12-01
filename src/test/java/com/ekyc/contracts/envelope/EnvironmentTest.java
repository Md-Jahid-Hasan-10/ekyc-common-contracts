package com.ekyc.contracts.envelope;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The value set of {@link Environment} is contract.
 *
 * <p>The outbox carries an {@code environment} column and the publisher uses it to keep
 * sandbox events away from production consumers. Adding a value widens that check, and every
 * existing consumer's switch becomes non-exhaustive.
 */
class EnvironmentTest {

    @Test
    @DisplayName("has exactly SANDBOX, PRODUCTION in that order")
    void hasTheExactValueSet() {
        assertEquals(
                List.of(Environment.SANDBOX, Environment.PRODUCTION),
                Arrays.asList(Environment.values()),
                "the canonical value set comes from task-breakdown-v2.md §19.1");
    }

    @Test
    @DisplayName("has exactly 2 values")
    void hasTwoValues() {
        assertEquals(2, Environment.values().length);
    }
}
