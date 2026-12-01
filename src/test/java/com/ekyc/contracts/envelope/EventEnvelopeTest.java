package com.ekyc.contracts.envelope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The serialised shape of {@link EventEnvelope} IS the contract.
 *
 * <p>This test is not optional and it is not a smoke test. If the field set changes, every
 * consumer in both deployables changes with it — silently, unless something asserts it.
 */
class EventEnvelopeTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    /** The exact 9 field names. Anything else is a breaking change. */
    private static final Set<String> EXPECTED_FIELDS = Set.of(
            "eventId",
            "eventType",
            "version",
            "occurredAt",
            "clientId",
            "environment",
            "correlationId",
            "actor",
            "payload");

    private static EventEnvelope sampleEnvelope() {
        JsonNode payload = MAPPER.createObjectNode().put("documentId", "doc-123");
        return EventEnvelope.of(
                "3f2504e0-4f89-11d3-9a0c-0305e82c3301",
                "document.uploaded",
                Instant.parse("2026-11-30T10:15:00Z"),
                "7c9e6679-7425-40de-944b-e07fc1f90ae7",
                Environment.SANDBOX,
                "1b4e28ba-2fa1-11d2-883f-0016d3cca427",
                new Actor(ActorType.USER, "user-42"),
                payload);
    }

    @Test
    @DisplayName("serialises to exactly the 9 contract fields and nothing else")
    void serialisesToExactlyTheNineContractFields() throws Exception {
        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(sampleEnvelope()));

        Set<String> actual = new TreeSet<>();
        json.fieldNames().forEachRemaining(actual::add);

        assertEquals(EXPECTED_FIELDS, actual,
                "the envelope field set is the contract. Adding a field is allowed; removing or "
                        + "renaming one breaks every consumer. See MASTER.md task 2.1.");
        assertEquals(9, actual.size(), "the envelope has exactly 9 fields");
    }

    @Test
    @DisplayName("the serialised field names are exactly the contract names, in order")
    void serialisedFieldNamesAreInContractOrder() throws Exception {
        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(sampleEnvelope()));

        List<String> names = collectFieldNames(json);


        assertEquals(
                List.of("eventId", "eventType", "version", "occurredAt", "clientId", "environment",
                        "correlationId", "actor", "payload"),
                names,
                "field order is fixed so the serialised form is byte-stable across producers");
    }

    @Test
    @DisplayName("round-trips through deserialisation without losing anything")
    void roundTripsThroughDeserialisation() throws Exception {
        EventEnvelope original = sampleEnvelope();

        String json = MAPPER.writeValueAsString(original);
        EventEnvelope roundTripped = MAPPER.readValue(json, EventEnvelope.class);

        assertEquals(original, roundTripped);
    }

    @Test
    @DisplayName("correlationId survives serialisation — the audit trace depends on it")
    void correlationIdSurvivesSerialisation() throws Exception {
        EventEnvelope original = sampleEnvelope();

        EventEnvelope roundTripped =
                MAPPER.readValue(MAPPER.writeValueAsString(original), EventEnvelope.class);

        assertNotNull(roundTripped.correlationId());
        assertEquals(original.correlationId(), roundTripped.correlationId(),
                "correlationId traces one customer action from the API log, through the worker "
                        + "log, into the stored audit_events row. If it drops, the trace breaks.");
    }

    @Test
    @DisplayName("occurredAt is written as an ISO-8601 instant, not a timestamp number")
    void occurredAtIsIso8601() throws Exception {
        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(sampleEnvelope()));

        assertTrue(json.get("occurredAt").isTextual(), "occurredAt must be a string");
        assertEquals("2026-11-30T10:15:00Z", json.get("occurredAt").asText());
    }

    @Test
    @DisplayName("actor serialises as { type, id }")
    void actorSerialisesAsTypeAndId() throws Exception {
        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(sampleEnvelope()));

        JsonNode actor = json.get("actor");
        assertEquals(Set.of("type", "id"), Set.copyOf(collectFieldNames(actor)));
        assertEquals("USER", actor.get("type").asText());
        assertEquals("user-42", actor.get("id").asText());
    }

    /** The field names of a JSON object, in the order they appear. */
    private static List<String> collectFieldNames(JsonNode node) {
        List<String> names = new java.util.ArrayList<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    @Test
    @DisplayName("version starts at 1 and the of() factory sets it")
    void versionIsSetByTheFactory() {
        assertEquals(1, EventEnvelope.CURRENT_VERSION);
        assertEquals(1, sampleEnvelope().version());
    }

    @Test
    @DisplayName("the idempotency key and the tenant are required")
    void requiredFieldsAreEnforced() {
        JsonNode payload = MAPPER.createObjectNode();

        assertThrowsNpe(() -> EventEnvelope.of(null, "document.uploaded", Instant.now(),
                "client-1", Environment.SANDBOX, "corr-1", new Actor(ActorType.USER, "u-1"), payload));
        assertThrowsNpe(() -> EventEnvelope.of("evt-1", "document.uploaded", Instant.now(),
                null, Environment.SANDBOX, "corr-1", new Actor(ActorType.USER, "u-1"), payload));
        assertThrowsNpe(() -> EventEnvelope.of("evt-1", "document.uploaded", Instant.now(),
                "client-1", Environment.SANDBOX, "corr-1", null, payload));
    }

    @Test
    @DisplayName("a null payload is allowed — an event may carry no detail")
    void nullPayloadIsAllowed() throws Exception {
        EventEnvelope envelope = EventEnvelope.of(
                "evt-1", "document.uploaded", Instant.now(), "client-1",
                Environment.SANDBOX, "corr-1", new Actor(ActorType.SYSTEM, "poller"), null);

        assertNull(envelope.payload());

        // The field is still present in the JSON — it is one of the 9 contract fields, and
        // dropping it would change the shape.
        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(envelope));
        assertTrue(json.has("payload"), "payload is always present, even when null");
        assertTrue(json.get("payload").isNull());
    }

    private static void assertThrowsNpe(Runnable runnable) {
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class, runnable::run);
    }
}
