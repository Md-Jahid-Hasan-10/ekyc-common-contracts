package com.ekyc.contracts.api;

import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The envelope every HTTP response uses — success or failure.
 *
 * <p>This is the shape the bank's integration sees and the shape Yamin's
 * {@code api/client.ts} unwraps. There is exactly one shape for every response, so a
 * consumer never has to guess.
 *
 * <p><strong>Exactly one of {@code data} or {@code error} is non-null — never both, never
 * neither.</strong> That invariant is enforced in the canonical constructor, so it cannot be
 * violated by accident:
 *
 * <ul>
 *   <li>both set → {@link IllegalArgumentException}. A response that carries a payload
 *       <em>and</em> an error leaves the consumer guessing which one to believe.</li>
 *   <li>neither set → {@link IllegalArgumentException}. A response with no payload and no
 *       error is a malformed response, not an empty success. Use {@link #empty(String)} for
 *       a success that genuinely has nothing to return.</li>
 * </ul>
 *
 * <p><strong>{@code requestId} is the correlation id.</strong> It is what support quotes when
 * a customer reports a problem, and it is the same value carried on the {@code X-Correlation-Id}
 * header and on every log line and audit row for that request. It is never null.
 *
 * @param <T>      the payload type
 * @param data     the payload, or null when this is an error response
 * @param error    the error, or null when this is a success response
 * @param requestId the correlation id for this request. Never null
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ApiResponse<T>(T data, ApiError error, String requestId) {

    public ApiResponse {
        Objects.requireNonNull(requestId, "requestId is required — it is the correlation id "
                + "support quotes and every log line for this request carries");

        if (data != null && error != null) {
            throw new IllegalArgumentException(
                    "ApiResponse cannot carry both data and error. A consumer must never have "
                            + "to guess which one to believe.");
        }
        if (data == null && error == null) {
            throw new IllegalArgumentException(
                    "ApiResponse must carry exactly one of data or error. For a success with no "
                            + "payload use ApiResponse.empty(requestId).");
        }
    }

    /** A success response carrying a payload. */
    public static <T> ApiResponse<T> success(T data, String requestId) {
        return new ApiResponse<>(data, null, requestId);
    }

    /** A failure response carrying an error. */
    public static <T> ApiResponse<T> failure(ApiError error, String requestId) {
        return new ApiResponse<>(null, error, requestId);
    }

    /**
     * A success response with no payload — a 204-style "accepted, nothing to return".
     *
     * <p>Use this rather than passing null data to {@link #success}, which the invariant
     * forbids.
     *
     * <p>The {@code data} field serialises as an empty JSON object, never as null. A consumer
     * can therefore always read {@code data.x} without first checking whether {@code data} is
     * null.
     */
    public static ApiResponse<Map<String, Object>> empty(String requestId) {
        return new ApiResponse<>(Map.of(), null, requestId);
    }

    /**
     * Whether this response is a failure.
     *
     * <p><strong>Named {@code failure} rather than {@code isError} deliberately.</strong> A
     * method starting with {@code is} looks like a bean getter to Jackson, and on a record
     * Jackson would then serialise it as a property called {@code error} — colliding with
     * the real {@code error} component. The result was {@code "error": false} on every
     * success response, which is not merely ugly: it made the JSON un-deserialisable,
     * because Jackson tried to read {@code false} back into an {@link ApiError}.
     *
     * <p>{@code @JsonIgnore} makes the intent explicit and survives a future rename of the
     * accessor back to a bean-style name.
     */
    @JsonIgnore
    public boolean isFailure() {
        return error != null;
    }
}
