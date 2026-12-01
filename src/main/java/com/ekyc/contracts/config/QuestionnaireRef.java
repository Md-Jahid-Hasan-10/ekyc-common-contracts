package com.ekyc.contracts.config;

import java.util.Objects;

/**
 * A reference to a questionnaire definition — not the definition itself.
 *
 * <p>Canonical source: PRD §10 (Questionnaires) and §7.1.
 *
 * <p>PRD §10: *"Definition: Per tenant, referenced by {@code config_version}"*. So the config
 * version holds a <strong>pointer</strong>; the questions themselves are a separate, per-tenant
 * artefact. That is what makes §7.1's promise work — a customer resuming three days later
 * gets the questionnaire <em>they started with</em>, because the version they pinned points at
 * a frozen definition, not at "whatever the questionnaire is today".
 *
 * <p>For the same reason this is a reference and not an inline list of questions: the V1
 * minimum answer types (text, single choice, multi choice, boolean — PRD §10) are the
 * definition's business, and the authoring UI is deferred to Phase 4. Embedding questions in
 * the config payload would mean every config publish copied the whole definition, and the
 * definition would then have two sources of truth.
 *
 * <p>The {@code null} case is meaningful: a tenant with no questionnaire configured. The
 * QUESTIONNAIRE step is optional (PRD §5.2 — *"Requires: none"*), so a config version without
 * one is perfectly valid. The reference is therefore null, not an empty placeholder.
 */
public record QuestionnaireRef(String questionnaireId, int version) {

    public QuestionnaireRef {
        if (questionnaireId == null || questionnaireId.isBlank()) {
            throw new IllegalArgumentException("questionnaireId is required — a reference with no "
                    + "id points at nothing");
        }
        if (version < 1) {
            throw new IllegalArgumentException("questionnaire version must be 1 or greater, was: "
                    + version);
        }
    }

    public static QuestionnaireRef of(String questionnaireId, int version) {
        return new QuestionnaireRef(questionnaireId, version);
    }
}
