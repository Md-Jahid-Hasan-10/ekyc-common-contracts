package com.ekyc.contracts.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * The capture-quality thresholds, and the one place they are written down.
 *
 * <h2>Why this is the shared contract</h2>
 *
 * <p>There are TWO quality checks on a captured identity document, and they must agree:
 *
 * <ul>
 *   <li>the <strong>in-browser</strong> check — MASTER.md task 8.16, in {@code ekyc-web}.
 *       It is a UX affordance: it tells the customer "the photo is too dark" before
 *       they upload it, and saves them a round trip to the server.</li>
 *   <li>the <strong>server-side</strong> gate — MASTER.md task 8.13, in {@code ekyc-worker}.
 *       It is the AUTHORITATIVE check, because a client can bypass the browser check
 *       entirely. Nothing in a customer's control decides whether their upload is
 *       accepted.</li>
 * </ul>
 *
 * <p><strong>If the two disagree, the customer is stuck.</strong> They hold a photo up to
 * the camera, the browser says "that is fine", they upload it, and the server rejects it
 * with {@code DOCUMENT_QUALITY_FAILED} and no explanation of what was wrong with a photo
 * the browser just approved. The thresholds are therefore ONE set of numbers, not two
 * implementations that happen to be similar.
 *
 * <h2>Why the numbers live in a JSON resource and not in Java constants</h2>
 *
 * <p>{@code ekyc-web} is independent of the Java build — it never imports the contracts jar
 * (MASTER.md, §5: "It never imports the contracts jar, so a frontend change can never break
 * the Java build"). So a Java constant here cannot reach the browser without one of:
 *
 * <ul>
 *   <li>a <strong>codegen step</strong> that emits a TypeScript copy — which is a SECOND copy
 *       of the numbers, and a build-order dependency the web repo does not have;</li>
 *   <li>the browser <strong>fetching the numbers from the API</strong> at runtime — which
 *       would make the client check only as good as the network, and would let the client
 *       check silently degrade to "no check" if the fetch failed.</li>
 * </ul>
 *
 * <p>A JSON file that both sides read is the one option that needs no pipeline and no
 * runtime dependency. The web repo's copy is checked against this one by
 * {@code npm run check:thresholds}, which fails its CI build on a mismatch — so the
 * agreement is proved by a gate rather than by hope.
 *
 * <p><strong>What must agree is the NUMBER, not the arithmetic.</strong> The metrics
 * themselves — how to compute the variance of the Laplacian, how to find the quadrilateral —
 * are implementations, and each side has one in its own language. What this contract fixes
 * is the threshold and any parameter that changes what the metric MEANS (the analysis
 * width, the luminance cut-off, the frame inset).
 *
 * <h2>Reading it</h2>
 *
 * <p>{@link #load()} reads the packaged resource. It throws if the resource is missing or
 * malformed, rather than falling back to a default — a silently-defaulted threshold set is
 * exactly the disagreement this class exists to prevent, and it would fail in production
 * rather than at startup.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CaptureQualityConfig(@JsonProperty("version") int version,
                                   Blur blur,
                                   Glare glare,
                                   Exposure exposure,
                                   Frame frame,
                                   AutoCrop autoCrop) {

    /**
     * The blur metric's thresholds.
     *
     * @param minVariance the variance-of-Laplacian below which the capture is too blurry
     * @param analysisWidth the width the image is downsampled to before the metric runs
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Blur(double minVariance, int analysisWidth) {

        public Blur {
            if (minVariance < 0.0) {
                throw new IllegalArgumentException("minVariance must not be negative, was: "
                        + minVariance);
            }
            if (analysisWidth < 32) {
                throw new IllegalArgumentException("analysisWidth must be at least 32, was: "
                        + analysisWidth);
            }
        }
    }

    /**
     * The glare metric's thresholds.
     *
     * @param maxRatio the proportion of blown-out pixels above which the capture fails
     * @param luminanceThreshold the luminance above which a pixel counts as blown out
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Glare(double maxRatio, int luminanceThreshold) {

        public Glare {
            if (maxRatio < 0.0 || maxRatio > 1.0) {
                throw new IllegalArgumentException("maxRatio must be between 0 and 1, was: "
                        + maxRatio);
            }
            if (luminanceThreshold < 1 || luminanceThreshold > 255) {
                throw new IllegalArgumentException(
                        "luminanceThreshold must be between 1 and 255, was: "
                                + luminanceThreshold);
            }
        }
    }

    /**
     * The exposure metric's thresholds.
     *
     * @param minMean the mean luminance below which the capture is too dark
     * @param maxMean the mean luminance above which the capture is too bright
     * @param minContrastRatio the contrast ratio below which the capture has too little detail
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Exposure(double minMean, double maxMean, double minContrastRatio) {

        public Exposure {
            if (minMean < 0.0 || minMean > 255.0) {
                throw new IllegalArgumentException("minMean must be between 0 and 255, was: "
                        + minMean);
            }
            if (maxMean < 0.0 || maxMean > 255.0) {
                throw new IllegalArgumentException("maxMean must be between 0 and 255, was: "
                        + maxMean);
            }
            if (minMean >= maxMean) {
                throw new IllegalArgumentException(
                        "minMean must be below maxMean, was: " + minMean + " and " + maxMean);
            }
            if (minContrastRatio < 0.0 || minContrastRatio > 1.0) {
                throw new IllegalArgumentException(
                        "minContrastRatio must be between 0 and 1, was: " + minContrastRatio);
            }
        }
    }

    /**
     * The framing metric's thresholds.
     *
     * @param minCornerInset how far inside the frame a document corner must be, in pixels
     * @param minAreaRatio the fraction of the frame the document must cover
     * @param minDocumentVertices the number of corners the detector must find
     * @param cannyLowThreshold the lower Canny edge threshold
     * @param cannyHighThreshold the upper Canny edge threshold
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Frame(int minCornerInset,
                        double minAreaRatio,
                        int minDocumentVertices,
                        int cannyLowThreshold,
                        int cannyHighThreshold) {

        public Frame {
            if (minCornerInset < 0) {
                throw new IllegalArgumentException("minCornerInset must not be negative, was: "
                        + minCornerInset);
            }
            if (minAreaRatio < 0.0 || minAreaRatio > 1.0) {
                throw new IllegalArgumentException("minAreaRatio must be between 0 and 1, was: "
                        + minAreaRatio);
            }
            if (minDocumentVertices < 3) {
                throw new IllegalArgumentException(
                        "minDocumentVertices must be at least 3 (a triangle), was: "
                                + minDocumentVertices);
            }
            if (cannyLowThreshold < 0 || cannyLowThreshold > 255) {
                throw new IllegalArgumentException("cannyLowThreshold must be between 0 and 255");
            }
            if (cannyHighThreshold <= cannyLowThreshold) {
                throw new IllegalArgumentException(
                        "cannyHighThreshold must be above cannyLowThreshold, was: "
                                + cannyHighThreshold + " and " + cannyLowThreshold);
            }
        }
    }

    /**
     * The auto-crop's settings.
     *
     * @param outputWidth the width of the rectified image
     * @param outputHeight the height of the rectified image
     * @param enable whether the auto-crop runs at all
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AutoCrop(int outputWidth, int outputHeight, boolean enable) {

        public AutoCrop {
            if (outputWidth < 32 || outputHeight < 32) {
                throw new IllegalArgumentException(
                        "the auto-crop output must be at least 32x32, was: "
                                + outputWidth + "x" + outputHeight);
            }
        }
    }

    /**
     * The classpath location of the thresholds.
     */
    public static final String RESOURCE = "/capture-quality.json";

    public CaptureQualityConfig {
        if (version < 1) {
            throw new IllegalArgumentException("the threshold version must be 1 or greater, was: "
                    + version);
        }
        Objects.requireNonNull(blur, "blur is required");
        Objects.requireNonNull(glare, "glare is required");
        Objects.requireNonNull(exposure, "exposure is required");
        Objects.requireNonNull(frame, "frame is required");
        Objects.requireNonNull(autoCrop, "autoCrop is required");
    }

    /**
     * Reads the packaged thresholds.
     *
     * @throws IllegalStateException if the resource is missing or cannot be parsed
     */
    public static CaptureQualityConfig load() {
        ObjectMapper mapper = new ObjectMapper();
        // The JSON carries "$comment" keys, which Jackson does not know. They are
        // documentation, not data, so they are ignored rather than allowed to fail
        // the parse.
        mapper.configure(com.fasterxml.jackson.databind.DeserializationFeature
                .FAIL_ON_UNKNOWN_PROPERTIES, false);
        try (InputStream in = CaptureQualityConfig.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(
                        "the capture-quality thresholds are missing from the jar at " + RESOURCE
                                + " — the browser and the server would then disagree about the "
                                + "thresholds, which is the failure this file exists to prevent");
            }
            return mapper.readValue(in, CaptureQualityConfig.class);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "the capture-quality thresholds at " + RESOURCE + " could not be read", e);
        }
    }
}
