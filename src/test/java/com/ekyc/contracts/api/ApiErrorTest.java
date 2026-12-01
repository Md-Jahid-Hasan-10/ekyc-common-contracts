package com.ekyc.contracts.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link ApiError} separates the stable identifier from the human message.
 *
 * <p>The distinction is the whole point: a bank's integration branches on {@code code}, and
 * {@code message} may be reworded at any time.
 */
class ApiErrorTest {

    @Test
    @DisplayName("code and message are required")
    void codeAndMessageAreRequired() {
        assertThrows(NullPointerException.class, () -> new ApiError(null, "a message", Map.of()));
        assertThrows(NullPointerException.class, () -> new ApiError("a.code", null, Map.of()));
    }

    @Test
    @DisplayName("the code is kept verbatim — it is never prettified or lowercased")
    void codeIsKeptVerbatim() {
        ApiError error = ApiError.of("auth.invalid_credentials", "Email or password is incorrect");

        assertEquals("auth.invalid_credentials", error.code());
    }

    @Test
    @DisplayName("the message is kept verbatim")
    void messageIsKeptVerbatim() {
        ApiError error = ApiError.of("a.code", "Something human-readable happened");

        assertEquals("Something human-readable happened", error.message());
    }

    @Test
    @DisplayName("a null details map becomes an empty map, never stays null")
    void nullDetailsBecomeEmptyMap() {
        ApiError error = new ApiError("a.code", "a message", null);

        assertEquals(Map.of(), error.details());
    }

    @Test
    @DisplayName("details are copied defensively — a later mutation cannot change the error")
    void detailsAreCopiedDefensively() {
        Map<String, Object> mutable = new java.util.HashMap<>();
        mutable.put("field", "value");

        ApiError error = new ApiError("a.code", "a message", mutable);
        mutable.put("field", "changed");
        mutable.put("extra", "added");

        assertEquals(Map.of("field", "value"), error.details());
    }

    @Test
    @DisplayName("the field() helper produces a validation error naming the field")
    void fieldHelperNamesTheField() {
        ApiError error = ApiError.field("nid", "must not be blank");

        assertEquals("validation.failed", error.code());
        assertEquals(Map.of("nid", "must not be blank"), error.details());
    }

    @Test
    @DisplayName("is a value type")
    void isAValueType() {
        ApiError a = ApiError.of("a.code", "a message");
        ApiError b = ApiError.of("a.code", "a message");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    @DisplayName("the same code with a different message is a different error")
    void messageIsPartOfEquality() {
        ApiError a = ApiError.of("a.code", "first message");
        ApiError b = ApiError.of("a.code", "second message");

        assertTrue(!a.equals(b));
    }
}
