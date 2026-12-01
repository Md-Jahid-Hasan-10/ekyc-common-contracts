package com.ekyc.contracts.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.ekyc.contracts.domain.RiskGrade;
import com.ekyc.contracts.domain.StepType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The config snapshot is what a session pins, so it has to survive the round trip intact.
 *
 * <p>A session that resumes three days later reads this payload back (PRD §7.1). If the
 * round trip loses a dependency or drops a null, the flow it resumes is not the flow the
 * customer started with.
 */
class ConfigVersionPayloadTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    /**
     * The PRD §5.2 dependency graph, with all nine step types, mixed enabled and disabled,
     * mixed required and optional.
     */
    private static List<ModuleConfig> theNineModules() {
        List<ModuleConfig> modules = new ArrayList<>();

        // PHONE_OTP — mandatory, always first, no prerequisites.
        modules.add(new ModuleConfig(StepType.PHONE_OTP, true, true, 0, List.of(), null));

        // ID_VERIFICATION — requires PHONE_OTP.
        modules.add(new ModuleConfig(StepType.ID_VERIFICATION, true, true, 1,
                List.of(StepType.PHONE_OTP), null));

        // LIVENESS — requires PHONE_OTP.
        modules.add(new ModuleConfig(StepType.LIVENESS, true, true, 2,
                List.of(StepType.PHONE_OTP), null));

        // FACE_MATCH — requires LIVENESS *and* ID_VERIFICATION. The non-trivial edge.
        modules.add(new ModuleConfig(StepType.FACE_MATCH, true, true, 3,
                List.of(StepType.LIVENESS, StepType.ID_VERIFICATION), null));

        // QUESTIONNAIRE — optional module, no prerequisites.
        modules.add(new ModuleConfig(StepType.QUESTIONNAIRE, true, false, 4,
                List.of(), "RETRY"));

        // PROOF_OF_ADDRESS — stub in V1, and disabled in this config.
        modules.add(new ModuleConfig(StepType.PROOF_OF_ADDRESS, false, false, 5,
                List.of(), null));

        // E_SIGNATURE — stub in V1, enabled but optional, with a failure policy.
        modules.add(new ModuleConfig(StepType.E_SIGNATURE, true, false, 6,
                List.of(), "SKIP"));

        // EMAIL_OTP — optional module, no prerequisites.
        modules.add(new ModuleConfig(StepType.EMAIL_OTP, true, false, 7,
                List.of(), "ABANDON"));

        // BRANCH_DETAILS — mandatory for every application.
        modules.add(new ModuleConfig(StepType.BRANCH_DETAILS, true, true, 8,
                List.of(), null));

        return modules;
    }

    private static RiskConfig theRiskConfig() {
        return new RiskConfig(3,
                List.of(
                        RiskFactor.automatic("PEP_HIT", 40.0),
                        RiskFactor.automatic("FACE_MATCH_BAND", 25.0),
                        RiskFactor.makerCompleted("KYC_CATEGORY", 15.0),
                        RiskFactor.makerCompleted("SOURCE_OF_FUNDS", 20.0)),
                List.of(
                        RiskThreshold.of("LOW_BAND", RiskGrade.LOW, 0.0),
                        RiskThreshold.of("MEDIUM_BAND", RiskGrade.MEDIUM, 40.0),
                        RiskThreshold.of("HIGH_BAND", RiskGrade.HIGH, 70.0)));
    }

    private static ConfigVersionPayload thePayload() {
        return new ConfigVersionPayload(7,
                theNineModules(),
                theRiskConfig(),
                QuestionnaireRef.of("0f8fad5b-d9cb-469f-a165-70867728950e", 2));
    }

    @Test
    @DisplayName("a payload with all nine modules round-trips through JSON")
    void payloadRoundTrips() throws Exception {
        ConfigVersionPayload original = thePayload();

        String json = MAPPER.writeValueAsString(original);
        ConfigVersionPayload back = MAPPER.readValue(json, ConfigVersionPayload.class);

        assertEquals(original, back);
    }

    @Test
    @DisplayName("the round-tripped payload keeps every module, in order")
    void roundTripKeepsEveryModule() throws Exception {
        ConfigVersionPayload back = MAPPER.readValue(
                MAPPER.writeValueAsString(thePayload()), ConfigVersionPayload.class);

        assertEquals(9, back.modules().size());
        for (ModuleConfig module : theNineModules()) {
            assertEquals(module, back.moduleFor(module.stepType()),
                    "module lost or altered in the round trip: " + module.stepType());
        }
    }

    @Test
    @DisplayName("the round-tripped payload keeps the dependency graph intact")
    void roundTripKeepsDependencies() throws Exception {
        ConfigVersionPayload back = MAPPER.readValue(
                MAPPER.writeValueAsString(thePayload()), ConfigVersionPayload.class);

        ModuleConfig faceMatch = back.moduleFor(StepType.FACE_MATCH);
        assertNotNull(faceMatch);
        assertEquals(List.of(StepType.LIVENESS, StepType.ID_VERIFICATION), faceMatch.dependsOn(),
                "FACE_MATCH requires LIVENESS and ID_VERIFICATION (PRD 5.2). If a dependency is "
                        + "lost in the round trip, the resumed flow is not the original flow.");

        ModuleConfig idVerification = back.moduleFor(StepType.ID_VERIFICATION);
        assertEquals(List.of(StepType.PHONE_OTP), idVerification.dependsOn());
    }

    @Test
    @DisplayName("the round-tripped payload keeps the risk config")
    void roundTripKeepsRiskConfig() throws Exception {
        ConfigVersionPayload back = MAPPER.readValue(
                MAPPER.writeValueAsString(thePayload()), ConfigVersionPayload.class);

        assertEquals(3, back.risk().version());
        assertEquals(4, back.risk().factors().size());
        assertEquals(3, back.risk().thresholds().size());
        assertEquals(RiskFactor.makerCompleted("SOURCE_OF_FUNDS", 20.0),
                back.risk().factors().get(3),
                "a maker-completed factor must stay maker-completed across the round trip");
    }

    @Test
    @DisplayName("the round-tripped payload keeps the questionnaire reference")
    void roundTripKeepsQuestionnaireRef() throws Exception {
        ConfigVersionPayload back = MAPPER.readValue(
                MAPPER.writeValueAsString(thePayload()), ConfigVersionPayload.class);

        assertEquals("0f8fad5b-d9cb-469f-a165-70867728950e", back.questionnaire().questionnaireId());
        assertEquals(2, back.questionnaire().version());
    }

    @Test
    @DisplayName("the enabled and disabled modules survive the round trip")
    void enabledAndDisabledSurvive() throws Exception {
        ConfigVersionPayload back = MAPPER.readValue(
                MAPPER.writeValueAsString(thePayload()), ConfigVersionPayload.class);

        assertTrue(back.moduleFor(StepType.PROOF_OF_ADDRESS).enabled() == false,
                "PROOF_OF_ADDRESS is disabled in this config and must stay disabled");
        assertTrue(back.moduleFor(StepType.EMAIL_OTP).enabled());
        assertFalse(back.moduleFor(StepType.EMAIL_OTP).required());
        assertTrue(back.moduleFor(StepType.BRANCH_DETAILS).required());
    }

    @Test
    @DisplayName("a null failurePolicy survives as an explicit null, not a dropped field")
    void nullFailurePolicySurvivesAsExplicitNull() throws Exception {
        String json = MAPPER.writeValueAsString(thePayload());

        assertTrue(json.contains("\"failurePolicy\":null"),
                "a null field must be an explicit null on the wire, never omitted. See D33.");

        ConfigVersionPayload back = MAPPER.readValue(json, ConfigVersionPayload.class);
        assertNull(back.moduleFor(StepType.PHONE_OTP).failurePolicy());
    }

    @Test
    @DisplayName("a payload with no questionnaire is still valid — the step is optional")
    void payloadWithoutQuestionnaireIsValid() throws Exception {
        ConfigVersionPayload noQuestionnaire = new ConfigVersionPayload(
                1, theNineModules(), theRiskConfig(), null);

        String json = MAPPER.writeValueAsString(noQuestionnaire);
        ConfigVersionPayload back = MAPPER.readValue(json, ConfigVersionPayload.class);

        assertNull(back.questionnaire());
        assertTrue(back.validate().isValid(),
                "QUESTIONNAIRE is optional (PRD 5.2), so a config without one is sound");
    }

    @Test
    @DisplayName("the payload validates — the PRD 5.2 graph is consistent")
    void thePrdGraphValidates() {
        ModuleConfig.ValidationResult result = thePayload().validate();

        assertTrue(result.isValid(),
                "the canonical PRD 5.2 dependency graph must be sound, but was: "
                        + result.violations());
    }

    @Test
    @DisplayName("enabledModules returns only the enabled ones, in position order")
    void enabledModulesAreInPositionOrder() {
        ConfigVersionPayload payload = thePayload();

        List<ModuleConfig> enabled = payload.enabledModules();

        assertEquals(8, enabled.size(), "PROOF_OF_ADDRESS is the only disabled one");
        assertEquals(StepType.PHONE_OTP, enabled.get(0).stepType());
        assertEquals(StepType.BRANCH_DETAILS, enabled.get(7).stepType());
        for (int i = 1; i < enabled.size(); i++) {
            assertTrue(enabled.get(i - 1).position() < enabled.get(i).position(),
                    "enabledModules must come back in execution order");
        }
    }
}
