package com.ekyc.contracts.config;

import java.util.List;
import java.util.Objects;

import com.ekyc.contracts.domain.RiskGrade;

/**
 * The risk half of a config version.
 *
 * <p>Canonical source: PRD §11 (Risk Assessment) and §7.1 (one config version covers workflow,
 * risk configuration and questionnaire references).
 *
 * <p>Three parts, and they are deliberately kept apart:
 *
 * <ul>
 *   <li><strong>factors</strong> — the inputs, each automatic or maker-completed;</li>
 *   <li><strong>weights</strong> — how much each factor contributes;</li>
 *   <li><strong>thresholds</strong> — the bands the resulting score is graded against.</li>
 * </ul>
 *
 * <p>The {@code version} is <strong>not</strong> the config version's own version. PRD §11.1:
 * *"The version used is stored on every risk result, for reproducibility."* A tenant may swap
 * its risk template inside a single config version; the risk version says which template was
 * in force, so a result computed months later can still be explained.
 *
 * <p>PRD §11.1 also splits risk configuration into two sources — platform-managed regulatory
 * templates (which a tenant <strong>cannot</strong> weaken) and bank-defined custom factors
 * (which a tenant may). That distinction lives in the API layer's publish validation; this
 * contract carries the data.
 *
 * <p>Note that nothing here is a score. PRD §11.4 forbids manual score override: the engine
 * always computes. This is a description of <em>how to compute</em>, never a stored verdict.
 */
public record RiskConfig(int version,
                         List<RiskFactor> factors,
                         List<RiskThreshold> thresholds) {

    public RiskConfig {
        if (version < 1) {
            throw new IllegalArgumentException("risk config version must be 1 or greater, was: "
                    + version);
        }
        factors = List.copyOf(Objects.requireNonNull(factors, "factors are required"));
        thresholds = List.copyOf(Objects.requireNonNull(thresholds, "thresholds are required"));
    }

    /**
     * The weight a named factor carries, or {@code null} if the factor is not configured.
     *
     * <p>Kept off the wire format — it is a lookup, not a field.
     */
    public Double weightOf(String factorName) {
        for (RiskFactor factor : factors) {
            if (factor.name().equals(factorName)) {
                return factor.weight();
            }
        }
        return null;
    }

    /**
     * The grade a score falls into, by taking the highest band it reaches.
     *
     * <p>Null when no band is configured for it.
     */
    public RiskGrade gradeFor(double score) {
        RiskGrade best = null;
        double bestFloor = Double.NEGATIVE_INFINITY;
        for (RiskThreshold threshold : thresholds) {
            if (score >= threshold.minimumScore() && threshold.minimumScore() > bestFloor) {
                bestFloor = threshold.minimumScore();
                best = threshold.grade();
            }
        }
        return best;
    }
}
