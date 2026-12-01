package com.ekyc.contracts.config;

import java.util.Objects;

/**
 * One input to the risk engine, with the weight it carries.
 *
 * <p>Canonical source: PRD §11.2 (the default factor list) and §11.1 (two sources, both
 * versioned).
 *
 * <p>A factor is a <strong>name</strong>, not a score. PRD §11.4: *"Manual score override is
 * forbidden. Makers complete factors; the engine always computes."* So a factor carries no
 * value here — only the identity of the thing being measured and how much it matters.
 *
 * <p>The {@code source} says where the value comes from:
 *
 * <ul>
 *   <li>{@code AUTOMATIC} — the platform derives it (a PEP hit, a face-match band, the
 *       applicant's age).</li>
 *   <li>{@code MAKER_COMPLETED} — a human must supply it (KYC category, source of funds,
 *       PEP self-declaration). PRD §11.2 marks these as *"Cannot be derived automatically"*.</li>
 * </ul>
 *
 * <p>The weight is the factor's contribution to the score. It is stored here, in the config
 * version, because the version used is stored on every risk result for reproducibility
 * (PRD §11.1).
 */
public record RiskFactor(String name, FactorSource source, double weight) {

    public RiskFactor {
        Objects.requireNonNull(name, "name is required — a factor without a name is not a factor");
        Objects.requireNonNull(source, "source is required — every factor is automatic or "
                + "maker-completed, and which one changes what the engine may assume about it");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (weight < 0.0) {
            throw new IllegalArgumentException("weight must not be negative for factor: " + name);
        }
    }

    public static RiskFactor automatic(String name, double weight) {
        return new RiskFactor(name, FactorSource.AUTOMATIC, weight);
    }

    public static RiskFactor makerCompleted(String name, double weight) {
        return new RiskFactor(name, FactorSource.MAKER_COMPLETED, weight);
    }

    /**
     * Where a factor's value comes from.
     *
     * <p>PRD §11.2.
     */
    public enum FactorSource {

        /** The platform derives the value. Nobody types it. */
        AUTOMATIC,

        /**
         * A Maker must complete it. These are the factors that cannot be derived automatically.
         *
         * <p>PRD §11.2 lists KYC category, source of funds and PEP self-declaration as examples.
         */
        MAKER_COMPLETED
    }
}
