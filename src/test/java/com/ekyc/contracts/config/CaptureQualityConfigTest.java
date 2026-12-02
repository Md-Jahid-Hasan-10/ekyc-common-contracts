package com.ekyc.contracts.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The tests for the capture-quality thresholds.
 *
 * <p><strong>What these tests are actually for.</strong> The thresholds are shared with a
 * TypeScript implementation in {@code ekyc-web}, and the failure mode of a mismatch is a
 * customer who passes the browser's check and fails the server's, with no explanation.
 * That failure is invisible from inside either repo — the browser's copy is correct on its
 * own terms and the server's copy is correct on its own terms.
 *
 * <p>So these tests do two jobs:
 *
 * <ol>
 *   <li>prove the packaged resource parses into a valid configuration — a malformed file
 *       would make the server fail at startup, on the first upload;</li>
 *   <li>prove the VALUES are sensible — a threshold of 0 for the glare ratio, or a blur
 *       threshold below the noise floor, would reject every capture or accept every
 *       capture, and neither would look like a bug in the numbers.</li>
 * </ol>
 */
class CaptureQualityConfigTest {

    @Test
    @DisplayName("the packaged thresholds parse into a configuration")
    void loadsFromTheClasspath() {
        CaptureQualityConfig config = CaptureQualityConfig.load();

        assertThat(config.blur().minVariance()).isGreaterThan(0.0);
        assertThat(config.blur().analysisWidth()).isGreaterThanOrEqualTo(32);
        assertThat(config.glare().maxRatio()).isBetween(0.0, 1.0);
        assertThat(config.glare().luminanceThreshold()).isBetween(1, 255);
        assertThat(config.exposure().minMean()).isLessThan(config.exposure().maxMean());
        assertThat(config.exposure().minContrastRatio()).isBetween(0.0, 1.0);
        assertThat(config.frame().minDocumentVertices()).isGreaterThanOrEqualTo(3);
        assertThat(config.frame().cannyHighThreshold())
                .isGreaterThan(config.frame().cannyLowThreshold());
        assertThat(config.autoCrop().outputWidth()).isGreaterThanOrEqualTo(32);
        assertThat(config.autoCrop().outputHeight()).isGreaterThanOrEqualTo(32);
    }

    @Test
    @DisplayName("the resource is actually in the jar, not just on the source tree")
    void theResourceIsPackaged() throws IOException {
        try (InputStream in = CaptureQualityConfig.class
                .getResourceAsStream(CaptureQualityConfig.RESOURCE)) {
            assertThat(in).as(
                    "capture-quality.json must be a resource of the contracts jar — the "
                            + "server resolves the thresholds from the classpath, and a "
                            + "resource that is not packaged is a server that cannot start")
                    .isNotNull();
        }
    }

    @Test
    @DisplayName("the glare luminance threshold is above the brightest legitimate paper")
    void theGlareThresholdCannotFireOnWhitePaper() {
        // A correctly exposed white document has pixels at or near 255. If the glare
        // threshold were below that, every good capture of a white ID card would be
        // rejected for glare — which is a rejection rate of nearly 100%, and it would
        // look like a bug in the glare metric rather than in the threshold.
        assertThat(CaptureQualityConfig.load().glare().luminanceThreshold())
                .as("must be at or just below 255 so only genuinely clipped highlights count")
                .isGreaterThanOrEqualTo(240);
    }

    @Test
    @DisplayName("the blur threshold is above the noise floor of a downsampled image")
    void theBlurThresholdIsAboveTheNoiseFloor() {
        // A flat, featureless image — a blank card, or a wall — has a variance of
        // essentially zero after downsampling. A threshold at or below zero would
        // reject everything; a threshold far above what a real document produces would
        // accept a blurred one. The bound asserted here is the loose one: the
        // threshold must be strictly positive, and the tightest realistic value is
        // checked by the frontend's synthetic-fixture tests, which is where the
        // number was actually measured.
        assertThat(CaptureQualityConfig.load().blur().minVariance())
                .as("a threshold at or below zero would reject every capture, including "
                        + "a perfectly sharp one")
                .isGreaterThan(0.0);
    }

    @Test
    @DisplayName("the exposure bounds are inside the possible range and do not overlap")
    void theExposureBoundsAreCoherent() {
        CaptureQualityConfig.Exposure exposure = CaptureQualityConfig.load().exposure();

        assertThat(exposure.minMean()).isBetween(0.0, 255.0);
        assertThat(exposure.maxMean()).isBetween(0.0, 255.0);
        assertThat(exposure.minMean()).isLessThan(exposure.maxMean());
    }

    @Test
    @DisplayName("the JSON carries a $comment on every threshold group")
    void everyGroupIsDocumented() throws IOException {
        // The $comment blocks are the only place the reasoning behind each number
        // lives. A threshold with no comment is a number nobody can change safely
        // later, and it will be changed anyway.
        try (InputStream in = CaptureQualityConfig.class
                .getResourceAsStream(CaptureQualityConfig.RESOURCE)) {
            JsonNode root = new ObjectMapper().readTree(in);

            for (String group : new String[]{"blur", "glare", "exposure", "frame", "autoCrop"}) {
                JsonNode node = root.get(group);
                assertThat(node).as("the %s group must exist", group).isNotNull();
                assertThat(node.get("$comment"))
                        .as("the %s group must carry a $comment explaining its numbers", group)
                        .isNotNull();
            }
        }
    }

    @Test
    @DisplayName("a configuration with an impossible bound is rejected at construction")
    void rejectsAnImpossibleConfiguration() {
        assertThatThrownBy(() -> new CaptureQualityConfig.Exposure(200.0, 100.0, 10.0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minMean must be below maxMean");

        assertThatThrownBy(() -> new CaptureQualityConfig.Glare(1.5, 245))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new CaptureQualityConfig.Glare(0.12, 300))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new CaptureQualityConfig.Frame(2, 0.08, 2, 50, 150))
                .as("fewer than three vertices is not a quadrilateral")
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new CaptureQualityConfig.Frame(2, 0.08, 4, 150, 50))
                .as("the high Canny threshold must be above the low one")
                .isInstanceOf(IllegalArgumentException.class);
    }
}
