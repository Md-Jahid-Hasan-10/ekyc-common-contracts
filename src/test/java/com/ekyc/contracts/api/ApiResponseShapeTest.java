package com.ekyc.contracts.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pins the API envelope to the shape the HLD specifies.
 *
 * <p>HLD §626–627:
 *
 * <pre>
 * Envelope: { "data": {...}, "error": null, "requestId": "..." }
 * Errors:   { "data": null, "error": { "code", "message", "details" }, "requestId": "..." }
 * </pre>
 *
 * <p>Yamin's {@code api/client.ts} unwraps this, and the bank's integration code branches on
 * it. If the shape drifts, the failure lands in a browser rather than in a compile error.
 */
class ApiResponseShapeTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @Test
    @DisplayName("the success shape matches the HLD exactly")
    void successShapeMatchesTheHld() throws Exception {
        ApiResponse<Map<String, Object>> response =
                ApiResponse.success(Map.of("sessionId", "s-1"), "req-1");

        assertEquals(
                """
                {"data":{"sessionId":"s-1"},"error":null,"requestId":"req-1"}""",
                MAPPER.writeValueAsString(response),
                "HLD 626: data object, error null, requestId");
    }

    @Test
    @DisplayName("the error shape matches the HLD exactly")
    void errorShapeMatchesTheHld() throws Exception {
        ApiResponse<Object> response = ApiResponse.failure(
                ApiError.of("auth.invalid_credentials", "Email or password is incorrect"), "req-2");

        assertEquals(
                """
                {"data":null,"error":{"code":"auth.invalid_credentials","message":"Email or password is incorrect","details":{}},"requestId":"req-2"}""",
                MAPPER.writeValueAsString(response),
                "HLD 627: data null, error object with code/message/details, requestId");
    }

    @Test
    @DisplayName("the error details carry the structured specifics")
    void errorDetailsCarryStructuredSpecifics() throws Exception {
        ApiResponse<Object> response = ApiResponse.failure(
                ApiError.of("validation.failed", "Validation failed",
                        Map.of("nid", "must not be blank")),
                "req-3");

        assertEquals(
                """
                {"data":null,"error":{"code":"validation.failed","message":"Validation failed","details":{"nid":"must not be blank"}},"requestId":"req-3"}""",
                MAPPER.writeValueAsString(response));
    }

    @Test
    @DisplayName("a list payload serialises inside the envelope")
    void listPayloadSerialisesInsideTheEnvelope() throws Exception {
        ApiResponse<List<String>> response =
                ApiResponse.success(List.of("session-1", "session-2"), "req-4");

        assertEquals(
                """
                {"data":["session-1","session-2"],"error":null,"requestId":"req-4"}""",
                MAPPER.writeValueAsString(response));
    }

    @Test
    @DisplayName("pagination metadata serialises inside the data payload")
    void paginationMetadataSerialisesInsideTheDataPayload() throws Exception {
        record SessionPage(List<String> sessions, PageMeta page) {
        }
        ApiResponse<SessionPage> response = ApiResponse.success(
                new SessionPage(List.of("s-1", "s-2"), new PageMeta(0, 20, 137)), "req-5");

        assertEquals(
                """
                {"data":{"sessions":["s-1","s-2"],"page":{"page":0,"size":20,"total":137}},"error":null,"requestId":"req-5"}""",
                MAPPER.writeValueAsString(response),
                "a paginated list carries its PageMeta inside data");
    }
}
