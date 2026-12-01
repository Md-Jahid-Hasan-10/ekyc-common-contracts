package com.ekyc.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import com.ekyc.contracts.api.ApiError;
import com.ekyc.contracts.api.ApiResponse;
import com.ekyc.contracts.envelope.Actor;
import com.ekyc.contracts.envelope.ActorType;
import com.ekyc.contracts.envelope.Environment;
import com.ekyc.contracts.envelope.EventEnvelope;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The shared mapper has to produce the wire format, not merely a JSON document.
 *
 * <p>Task 2.9's publish proof caught the reason this class exists: a consumer depending on
 * nothing but the contracts artifact could not serialise {@link EventEnvelope} at all,
 * because Jackson 2 will not write a {@code java.time.Instant} without the jsr310 module.
 */
class ContractMapperTest {

    private static final ObjectMapper MAPPER = ContractMapper.mapper();

    @Test
    @DisplayName("an Instant is written as ISO-8601, not as a number of seconds")
    void instantsAreIso8601() throws Exception {
        EventEnvelope envelope = EventEnvelope.of(
                "evt-1",
                "document.uploaded",
                Instant.parse("2026-12-01T10:00:00Z"),
                "client-1",
                Environment.SANDBOX,
                "corr-1",
                new Actor(ActorType.USER, "user-42"),
                JsonNodeFactory.instance.objectNode().put("documentId", "doc-1"));

        String json = MAPPER.writeValueAsString(envelope);

        assertTrue(json.contains("\"occurredAt\":\"2026-12-01T10:00:00Z\""),
                "an instant must be readable in a log, not a number of seconds. Got: " + json);
    }

    @Test
    @DisplayName("the envelope round-trips through the shared mapper")
    void envelopeRoundTrips() throws Exception {
        EventEnvelope envelope = EventEnvelope.of(
                "evt-1",
                "document.uploaded",
                Instant.parse("2026-12-01T10:00:00Z"),
                "client-1",
                Environment.SANDBOX,
                "corr-1",
                new Actor(ActorType.USER, "user-42"),
                JsonNodeFactory.instance.objectNode().put("documentId", "doc-1"));

        EventEnvelope back = MAPPER.readValue(MAPPER.writeValueAsString(envelope),
                EventEnvelope.class);

        assertEquals(envelope, back);
    }

    @Test
    @DisplayName("a null field is an explicit null on the wire, never omitted")
    void nullsAreExplicit() throws Exception {
        ApiError error = ApiError.of("SOME_CODE", "something went wrong");

        String json = MAPPER.writeValueAsString(error);

        assertTrue(json.contains("\"details\":null") || json.contains("\"details\":{}"),
                "details must be present on the wire. Got: " + json);
    }

    @Test
    @DisplayName("an unknown field is ignored, so an older consumer still reads a newer payload")
    void unknownFieldsAreIgnored() throws Exception {
        String json = "{\"eventId\":\"e\",\"eventType\":\"t\",\"version\":1,"
                + "\"occurredAt\":\"2026-12-01T10:00:00Z\",\"clientId\":\"c\","
                + "\"environment\":\"SANDBOX\",\"correlationId\":\"corr\","
                + "\"actor\":{\"type\":\"USER\",\"id\":\"u\"},\"payload\":{},"
                + "\"aFieldFromTheFuture\":\"surprise\"}";

        EventEnvelope back = MAPPER.readValue(json, EventEnvelope.class);

        assertNotNull(back);
        assertEquals("e", back.eventId());
    }

    @Test
    @DisplayName("the mapper does not write dates as timestamps")
    void datesAreNotTimestamps() throws Exception {
        JsonNode node = MAPPER.readTree(
                MAPPER.writeValueAsString(Instant.parse("2026-12-01T10:00:00Z")));

        assertTrue(node.isTextual(), "an Instant must serialise as a string, not a number");
    }

    @Test
    @DisplayName("the shared mapper is the same instance every time")
    void theMapperIsShared() {
        assertTrue(ContractMapper.mapper() == ContractMapper.mapper(),
                "the mapper is thread-safe once configured, so one instance is shared");
    }

    @Test
    @DisplayName("newMapper gives a copy that can be adjusted without affecting the shared one")
    void newMapperIsACopy() {
        ObjectMapper copy = ContractMapper.newMapper();
        copy.enable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        assertFalse(copy == ContractMapper.mapper());
        assertFalse(ContractMapper.mapper().isEnabled(
                com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS),
                "the shared mapper writes ISO-8601, not epoch numbers, and adjusting a copy "
                        + "must not change that");
        assertTrue(copy.isEnabled(
                com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS),
                "the copy takes the adjustment");
    }

    @Test
    @DisplayName("an ApiResponse round-trips through the shared mapper")
    void apiResponseRoundTrips() throws Exception {
        ApiResponse<String> response = ApiResponse.success("ok", "req-1");

        ApiResponse<?> back = MAPPER.readValue(MAPPER.writeValueAsString(response),
                ApiResponse.class);

        assertEquals("ok", back.data());
        assertEquals("req-1", back.requestId());
    }
}
