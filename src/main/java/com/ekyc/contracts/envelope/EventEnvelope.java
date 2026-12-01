package com.ekyc.contracts.envelope;

import java.time.Instant;
import java.util.Objects;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * The envelope every event travels in.
 *
 * <p>This is the single most important type in the system. The API produces it; the worker
 * consumes it. <strong>Never hand-write a second copy in the worker</strong> — if two copies
 * exist they will drift, and the drift will be silent: the JSON will still parse, the extra
 * field will just be ignored, and the audit trail will quietly stop matching the events.
 *
 * <p><strong>The serialised shape is the contract.</strong> Exactly these 9 fields, no more:
 *
 * <pre>{@code
 * {
 *   "eventId": "uuid",
 *   "eventType": "document.uploaded",
 *   "version": 1,
 *   "occurredAt": "2026-11-30T10:15:00Z",
 *   "clientId": "uuid",
 *   "environment": "SANDBOX",
 *   "correlationId": "uuid",
 *   "actor": { "type": "USER", "id": "uuid" },
 *   "payload": { }
 * }
 * }</pre>
 *
 * <p><strong>{@code eventId} is the idempotency key.</strong> Consumers dedup on it — it is
 * what the {@code shared.consumer_dedup} table is keyed on. It must be a UUID generated once
 * at the point of origin and never regenerated on retry; a producer that mints a fresh id on
 * every retry defeats deduplication entirely.
 *
 * <p><strong>{@code correlationId} must survive serialisation.</strong> It is how one
 * customer action is traced from the API log, through the worker log, into the stored
 * {@code audit_events} row. If it is dropped anywhere along the way, the trace breaks and the
 * audit trail becomes a pile of unrelated events.
 *
 * <p><strong>{@code version} is the payload schema version</strong>, starting at 1. It exists
 * for schema evolution: add fields, do not remove or rename. A consumer that does not
 * recognise a version must fail loudly rather than guess.
 */
public record EventEnvelope(
        String eventId,
        String eventType,
        int version,
        Instant occurredAt,
        String clientId,
        Environment environment,
        String correlationId,
        Actor actor,
        JsonNode payload) {

    /** The payload schema version this build of the contracts library produces. */
    public static final int CURRENT_VERSION = 1;

    public EventEnvelope {
        Objects.requireNonNull(eventId, "eventId is required — it is the idempotency key");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        Objects.requireNonNull(clientId, "clientId is required");
        Objects.requireNonNull(environment, "environment is required");
        Objects.requireNonNull(actor, "actor is required");
    }

    /**
     * Builds an envelope at the current payload schema version.
     *
     * <p>Prefer this over the canonical constructor: {@code version} is not a caller's
     * decision, it is the library's.
     */
    public static EventEnvelope of(
            String eventId,
            String eventType,
            Instant occurredAt,
            String clientId,
            Environment environment,
            String correlationId,
            Actor actor,
            JsonNode payload) {
        return new EventEnvelope(eventId, eventType, CURRENT_VERSION, occurredAt, clientId,
                environment, correlationId, actor, payload);
    }
}
