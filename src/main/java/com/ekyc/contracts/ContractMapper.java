package com.ekyc.contracts;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * The one {@link ObjectMapper} that knows how to write and read this contract.
 *
 * <p>The wire format is the contract. The enums travel as their exact names, the null fields
 * travel as explicit nulls, and the timestamps travel as ISO-8601 instants. Every one of those
 * is a decision, and a decision that lives in a consumer's own {@code ObjectMapper} is a
 * decision that will eventually be made differently in two places.
 *
 * <p>So the configuration lives here, once, next to the types it configures:
 *
 * <ul>
 *   <li>{@link JavaTimeModule} — {@code EventEnvelope.occurredAt} is an {@code Instant}, and
 *       Jackson 2 will not serialise {@code java.time} types without it. Without this the
 *       envelope cannot be written at all.</li>
 *   <li>{@link JsonInclude.Include#ALWAYS} — a null field is an explicit null on the wire,
 *       never omitted. See decision D33.</li>
 *   <li>{@code WRITE_DATES_AS_TIMESTAMPS} disabled — an instant is written as
 *       {@code 2026-12-01T10:00:00Z}, not as a number of seconds. A timestamp number is
 *       unreadable in a log and has to be converted by whoever reads it.</li>
 *   <li>{@code FAIL_ON_UNKNOWN_PROPERTIES} disabled — a consumer on an older contract must
 *       still read a payload from a newer one. The version field tells it what it is looking
 *       at; refusing to parse is not a way of handling that.</li>
 * </ul>
 *
 * <p><strong>Use this mapper</strong> for anything on the contract boundary — the Kafka
 * envelope, the API envelope, the config snapshot. A consumer is free to build its own
 * mapper for its own types; it should not build one to write ours.
 *
 * <p>The mapper is thread-safe once configured, so this one instance is shared.
 */
public final class ContractMapper {

    private static final ObjectMapper INSTANCE = build();

    private ContractMapper() {
        // A utility class. Not instantiable.
    }

    /**
     * The shared, fully configured mapper.
     */
    public static ObjectMapper mapper() {
        return INSTANCE;
    }

    /**
     * A fresh copy of the shared mapper, for a consumer that wants to adjust it without
     * affecting anyone else.
     */
    public static ObjectMapper newMapper() {
        return INSTANCE.copy();
    }

    private static ObjectMapper build() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .setSerializationInclusion(JsonInclude.Include.ALWAYS)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }
}
