package com.ekyc.contracts.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The API envelope shape is load-bearing.
 *
 * <p>Every response in the system — success or failure — has this shape. Yamin's
 * {@code api/client.ts} unwraps it, and the bank's integration code branches on it. If the
 * shape drifts, the failure lands in a browser, not in a compile error.
 */
class ApiResponseTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @Test
    @DisplayName("a success response carries data, a null error, and the requestId")
    void successCarriesDataAndNoError() {
        ApiResponse<Map<String, Object>> response =
                ApiResponse.success(Map.of("sessionId", "s-1"), "req-1");

        assertEquals(Map.of("sessionId", "s-1"), response.data());
        assertNull(response.error());
        assertEquals("req-1", response.requestId());
        assertFalse(response.isFailure());
    }

    @Test
    @DisplayName("an error response carries an error, a null data, and the requestId")
    void errorCarriesErrorAndNoData() {
        ApiResponse<Object> response = ApiResponse.failure(
                ApiError.of("auth.invalid_credentials", "Email or password is incorrect"), "req-2");

        assertNull(response.data());
        assertEquals("auth.invalid_credentials", response.error().code());
        assertEquals("Email or password is incorrect", response.error().message());
        assertEquals("req-2", response.requestId());
        assertTrue(response.isFailure());
    }

    @Test
    @DisplayName("a response can never carry both data and an error")
    void cannotCarryBothDataAndError() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ApiResponse<>(
                        Map.of("a", 1),
                        ApiError.of("some.code", "some message"),
                        "req-3"));

        assertTrue(ex.getMessage().contains("cannot carry both"),
                "the message should say what went wrong");
    }

    @Test
    @DisplayName("a response can never carry neither data nor an error")
    void cannotCarryNeitherDataNorError() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ApiResponse<>(null, null, "req-4"));

        assertTrue(ex.getMessage().contains("exactly one of data or error"));
    }

    @Test
    @DisplayName("requestId is required")
    void requestIdIsRequired() {
        assertThrows(NullPointerException.class,
                () -> new ApiResponse<>(Map.of("a", 1), null, null));
    }

    @Test
    @DisplayName("the success response serialises with a null error field")
    void successSerialisesWithNullError() throws Exception {
        ApiResponse<Map<String, Object>> response =
                ApiResponse.success(Map.of("sessionId", "s-1"), "req-1");

        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(response));

        assertEquals(Set.of("data", "error", "requestId"), fieldNames(json));
        assertTrue(json.get("data").isObject());
        assertTrue(json.get("error").isNull(), "error is present and null, not absent");
        assertEquals("req-1", json.get("requestId").asText());
    }

    @Test
    @DisplayName("the error response serialises with a null data field")
    void errorSerialisesWithNullData() throws Exception {
        ApiResponse<Object> response = ApiResponse.failure(
                ApiError.of("auth.invalid_credentials", "Email or password is incorrect"), "req-2");

        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(response));

        assertEquals(Set.of("data", "error", "requestId"), fieldNames(json));
        assertTrue(json.get("data").isNull(), "data is present and null, not absent");

        JsonNode error = json.get("error");
        assertEquals(Set.of("code", "message", "details"), fieldNames(error));
        assertEquals("auth.invalid_credentials", error.get("code").asText());
        assertEquals("Email or password is incorrect", error.get("message").asText());
        assertTrue(error.get("details").isObject(), "details is always an object, never absent");
    }

    @Test
    @DisplayName("both branches round-trip through deserialisation")
    void bothBranchesRoundTrip() throws Exception {
        ApiResponse<Map<String, Object>> success =
                ApiResponse.success(Map.of("sessionId", "s-1"), "req-1");
        ApiResponse<Object> failure = ApiResponse.failure(
                ApiError.of("not_found", "No such session"), "req-2");

        ApiResponse<?> successBack = MAPPER.readValue(
                MAPPER.writeValueAsString(success), ApiResponse.class);
        ApiResponse<?> failureBack = MAPPER.readValue(
                MAPPER.writeValueAsString(failure), ApiResponse.class);

        assertEquals(success, successBack);
        assertEquals(failure, failureBack);
    }

    @Test
    @DisplayName("an empty success serialises data as {} — the field is always an object")
    void emptySuccessSerialisesDataAsAnObject() throws Exception {
        ApiResponse<?> response = ApiResponse.empty("req-5");

        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(response));

        assertTrue(json.get("data").isObject());
        assertTrue(json.get("data").isEmpty(), "data is an empty object, not null");
        assertTrue(json.get("error").isNull());
    }

    @Test
    @DisplayName("the error code survives a round-trip unchanged")
    void errorCodeSurvivesRoundTrip() throws Exception {
        ApiResponse<Object> response = ApiResponse.failure(
                ApiError.of("kyc.step_out_of_order", "Step cannot be submitted yet"), "req-6");

        ApiResponse<?> back = MAPPER.readValue(MAPPER.writeValueAsString(response), ApiResponse.class);

        assertEquals("kyc.step_out_of_order", back.error().code());
    }

    private static Set<String> fieldNames(JsonNode node) {
        Set<String> names = new java.util.LinkedHashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    @Test
    @DisplayName("error details carry the structured specifics")
    void errorDetailsCarryStructuredSpecifics() {
        ApiError error = ApiError.of("validation.failed", "Validation failed",
                Map.of("nid", "must not be blank"));

        assertEquals(Map.of("nid", "must not be blank"), error.details());
    }

    @Test
    @DisplayName("an error with no details carries an empty map, never null")
    void errorWithNoDetailsCarriesEmptyMap() {
        ApiError error = ApiError.of("not_found", "No such session");

        assertEquals(Map.of(), error.details());
    }

    @Test
    @DisplayName("a list payload survives a round-trip")
    void listPayloadSurvivesRoundTrip() throws Exception {
        ApiResponse<List<String>> response =
                ApiResponse.success(List.of("session-1", "session-2"), "req-7");

        ApiResponse<?> back = MAPPER.readValue(MAPPER.writeValueAsString(response), ApiResponse.class);

        assertEquals(List.of("session-1", "session-2"), back.data());
    }
}
