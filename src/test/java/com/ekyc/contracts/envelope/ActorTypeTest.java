package com.ekyc.contracts.envelope;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The value set of {@link ActorType} is contract.
 *
 * <p>Adding a value is a breaking change to every consumer's switch statements. Both
 * deployables switch on this exhaustively, so the cost of a silent addition is a runtime
 * {@code MissingCasesInEnumException} in production, not a compile error.
 */
class ActorTypeTest {

    @Test
    @DisplayName("has exactly USER, SERVICE, SYSTEM in that order")
    void hasTheExactValueSet() {
        assertEquals(
                List.of(ActorType.USER, ActorType.SERVICE, ActorType.SYSTEM),
                Arrays.asList(ActorType.values()),
                "the canonical value set comes from task-breakdown-v2.md §19.1. Do not add "
                        + "CUSTOMER or STAFF — see decision D18.");
    }

    @Test
    @DisplayName("has exactly 3 values")
    void hasThreeValues() {
        assertEquals(3, ActorType.values().length);
    }
}
