package com.ekyc.contracts.api;

import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The error half of the API envelope.
 *
 * <p>Every failure in the system returns this shape. The bank's integration code should never
 * have to guess the error format, and Yamin's {@code api/client.ts} unwraps it — so this is a
 * cross-repo contract, not an internal detail.
 *
 * <p><strong>{@code code} is a stable machine-readable identifier</strong> — a
 * {@code ReasonCode} value or a dotted string like {@code "auth.invalid_credentials"}. It is
 * what a bank's integration branches on, so it must not change once published.
 *
 * <p><strong>{@code message} is for humans</strong> and may change at any time. Never branch
 * on it, never parse it, never show it to a developer as an identifier.
 *
 * <p><strong>{@code details} carries the structured specifics</strong> — per-field validation
 * errors, the offending step, the conflicting value. It is optional: many errors have nothing
 * more to say.
 *
 * @param code    stable machine-readable error identifier, e.g. {@code "auth.invalid_credentials"}
 * @param message human-readable description. May change; never parse it
 * @param details optional structured specifics. Never null — an error with no extra context
 *                carries an empty map
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ApiError(String code, String message, Map<String, Object> details) {

    public ApiError {
        Objects.requireNonNull(code, "code is required — it is the machine-readable identifier");
        Objects.requireNonNull(message, "message is required");
        details = details == null ? Map.of() : Map.copyOf(details);
    }

    /** An error with no extra structured detail. */
    public static ApiError of(String code, String message) {
        return new ApiError(code, message, Map.of());
    }

    /** An error with structured detail. */
    public static ApiError of(String code, String message, Map<String, Object> details) {
        return new ApiError(code, message, details);
    }

    /** Convenience for the common "one field was wrong" case. */
    public static ApiError field(String field, String problem) {
        return new ApiError("validation.failed", "Validation failed", Map.of(field, problem));
    }
}
