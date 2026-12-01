package com.ekyc.contracts.envelope;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prints the serialised envelope so the shape can be eyeballed against the contract in
 * MASTER.md task 2.1.
 *
 * <p>This is a documentation test: it prints the real JSON and asserts it is stable. If it
 * fails, the contract JSON in MASTER.md needs updating too.
 */
class EventEnvelopeShapeTest {

    @Test
    @DisplayName("the serialised envelope matches the contract JSON exactly")
    void serialisedEnvelopeMatchesTheContract() throws Exception {
        ObjectMapper mapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();

        EventEnvelope envelope = EventEnvelope.of(
                "3f2504e0-4f89-11d3-9a0c-0305e82c3301",
                "document.uploaded",
                Instant.parse("2026-11-30T10:15:00Z"),
                "7c9e6679-7425-40de-944b-e07fc1f90ae7",
                Environment.SANDBOX,
                "1b4e28ba-2fa1-11d2-883f-0016d3cca427",
                new Actor(ActorType.USER, "user-42"),
                mapper.createObjectNode().put("documentId", "doc-123"));

        String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(envelope);

        System.out.println("=== EventEnvelope serialised form ===");
        System.out.println(json);
        System.out.println("=========================================");

        assertEquals(
                """
                {
                  "eventId" : "3f2504e0-4f89-11d3-9a0c-0305e82c3301",
                  "eventType" : "document.uploaded",
                  "version" : 1,
                  "occurredAt" : "2026-11-30T10:15:00Z",
                  "clientId" : "7c9e6679-7425-40de-944b-e07fc1f90ae7",
                  "environment" : "SANDBOX",
                  "correlationId" : "1b4e28ba-2fa1-11d2-883f-0016d3cca427",
                  "actor" : {
                    "type" : "USER",
                    "id" : "user-42"
                  },
                  "payload" : {
                    "documentId" : "doc-123"
                  }
                }""",
                json,
                "the serialised form is the contract. If this changes, MASTER.md task 2.1 and "
                        + "the HLD must change with it.");
    }
}
