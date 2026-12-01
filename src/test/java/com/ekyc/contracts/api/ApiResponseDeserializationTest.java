package com.ekyc.contracts.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The "exactly one of data or error" invariant must hold on the way IN, not just on the
 * way out.
 *
 * <p>{@link ApiResponse}'s canonical constructor rejects a response that carries both, or
 * neither. Jackson invokes that same constructor when it deserialises a record — so the
 * invariant is enforced on inbound JSON too.
 *
 * <p>That is a load-bearing property, and it was previously untested: the constructor path
 * was covered, the deserialisation path was not. A future change to the record's Jackson
 * annotations could have quietly removed the enforcement, and every bank integration
 * would have started receiving well-formed nonsense.
 */
class ApiResponseDeserializationTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @Test
    @DisplayName("a response carrying BOTH data and error is rejected on the way in")
    void bothDataAndErrorIsRejected() {
        String json = """
                {"data":{"x":1},"error":{"code":"C","message":"m"},"requestId":"r"}""";

        ValueInstantiationException thrown = assertThrows(
                ValueInstantiationException.class,
                () -> MAPPER.readValue(json, ApiResponse.class));

        assertEquals(true, thrown.getMessage().contains("both data and error"),
                "the failure must say what was wrong, got: " + thrown.getMessage());
    }

    @Test
    @DisplayName("a response carrying NEITHER data nor error is rejected on the way in")
    void neitherDataNorErrorIsRejected() {
        String json = """
                {"data":null,"error":null,"requestId":"r"}""";

        ValueInstantiationException thrown = assertThrows(
                ValueInstantiationException.class,
                () -> MAPPER.readValue(json, ApiResponse.class));

        assertEquals(true, thrown.getMessage().contains("exactly one of data or error"),
                "the failure must say what was wrong, got: " + thrown.getMessage());
    }

    @Test
    @DisplayName("a response with a null requestId is rejected on the way in")
    void nullRequestIdIsRejected() {
        String json = """
                {"data":{"x":1},"error":null,"requestId":null}""";

        assertThrows(ValueInstantiationException.class,
                () -> MAPPER.readValue(json, ApiResponse.class));
    }

    @Test
    @DisplayName("a valid success response is accepted")
    void validSuccessIsAccepted() throws Exception {
        String json = """
                {"data":{"x":1},"error":null,"requestId":"r"}""";

        ApiResponse<?> response = MAPPER.readValue(json, ApiResponse.class);

        assertEquals("r", response.requestId());
    }

    @Test
    @DisplayName("a valid error response is accepted")
    void validErrorIsAccepted() throws Exception {
        String json = """
                {"data":null,"error":{"code":"C","message":"m"},"requestId":"r"}""";

        ApiResponse<?> response = MAPPER.readValue(json, ApiResponse.class);

        assertEquals("C", response.error().code());
    }
}
