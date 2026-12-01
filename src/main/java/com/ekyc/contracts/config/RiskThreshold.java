package com.ekyc.contracts.config;

import java.util.Objects;

import com.ekyc.contracts.domain.RiskGrade;

/**
 * One band on the risk scale, and the score that crosses it.
 *
 * <p>Canonical source: PRD §11.2 — *"Face-match score band: score → band, not raw score"* — and
 * PRD §16.5, where {@code RISK_THRESHOLD_EXCEEDED} is a published reason code.
 *
 * <p>A threshold is deliberately <strong>not</strong> the raw score. PRD §11.2 is explicit that
 * factors are banded rather than compared against a raw number, so the contract carries a band
 * name and a cut-off, and the engine maps a score onto a band.
 *
 * <p>PRD §17.1 and §11.4 both draw the line that matters here: <strong>high risk never
 * auto-rejects</strong>. A high score routes the case to full Maker → Checker with mandatory
 * comments on both sides. A threshold in this contract says where the routing changes; it never
 * says the customer is refused.
 */
public record RiskThreshold(String band, RiskGrade grade, double minimumScore) {

    public RiskThreshold {
        Objects.requireNonNull(band, "band is required");
        Objects.requireNonNull(grade, "grade is required");
        if (band.isBlank()) {
            throw new IllegalArgumentException("band must not be blank");
        }
        if (minimumScore < 0.0) {
            throw new IllegalArgumentException("minimumScore must not be negative for band: " + band);
        }
    }

    public static RiskThreshold of(String band, RiskGrade grade, double minimumScore) {
        return new RiskThreshold(band, grade, minimumScore);
    }
}
