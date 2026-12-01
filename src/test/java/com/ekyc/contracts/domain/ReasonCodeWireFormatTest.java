package com.ekyc.contracts.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The code string is what the bank stores. The Java constant name is not.
 *
 * <p>{@link ReasonCode}'s class javadoc promises that the enum <em>name</em> may be renamed
 * while the <em>code string</em> may not — because the code string is already written into
 * the bank's own database, and its dashboards and regulatory reports group by it.
 *
 * <p>Jackson serialises an enum by {@code name()} by default. Without {@code @JsonValue} on
 * {@code code()}, a rename of the constant would silently rewrite the published code — the
 * one thing the javadoc says cannot happen. These tests hold that promise in place.
 */
class ReasonCodeWireFormatTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @Test
    @DisplayName("a reason code serialises as its code string, not as a number")
    void serialisesAsItsCodeString() throws Exception {
        assertEquals("\"PEP_HIT\"", MAPPER.writeValueAsString(ReasonCode.PEP_HIT));
    }

    @Test
    @DisplayName("every reason code serialises to exactly its own code string")
    void everyCodeSerialisesToItsOwnCode() throws Exception {
        for (ReasonCode reasonCode : ReasonCode.values()) {
            assertEquals("\"" + reasonCode.code() + "\"",
                    MAPPER.writeValueAsString(reasonCode),
                    "the wire format must be the code string, for: " + reasonCode.name());
        }
    }

    @Test
    @DisplayName("a reason code round-trips through its code string")
    void roundTripsThroughItsCodeString() throws Exception {
        for (ReasonCode reasonCode : ReasonCode.values()) {
            ReasonCode back = MAPPER.readValue(
                    MAPPER.writeValueAsString(reasonCode), ReasonCode.class);

            assertEquals(reasonCode, back);
        }
    }

    @Test
    @DisplayName("deserialising an unknown code fails loudly rather than coercing it")
    void unknownCodeFailsLoudly() {
        // A code from a future version must not be silently turned into a known one.
        // Attributing a decision to a reason the platform never gave is worse than failing.
        assertThrows(Exception.class,
                () -> MAPPER.readValue("\"A_CODE_FROM_THE_FUTURE\"", ReasonCode.class));
    }

    @Test
    @DisplayName("the programmatic lookup still returns null for an unknown code")
    void programmaticLookupStillReturnsNull() {
        // fromCode() and the JSON creator have different jobs. The programmatic lookup is
        // for reading stored records and must not crash on a code from a future version.
        assertNull(ReasonCode.fromCode("A_CODE_FROM_THE_FUTURE"));
        assertNull(ReasonCode.fromCode(null));
        assertNull(ReasonCode.fromCode(""));
    }
}
