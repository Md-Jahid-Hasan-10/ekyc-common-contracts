package com.ekyc.contracts.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.ekyc.contracts.domain.StepType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A config whose order contradicts its dependencies must be rejectable.
 *
 * <p>MASTER.md task 2.8 says so, and task 4.13's note repeats it: *"A config whose order
 * contradicts its {@code depends_on} must be rejected at publish time."* PRD §5.2 is why it
 * matters — the API refuses out-of-order steps, so a config that contradicts itself produces a
 * flow that dead-ends with no explanation for the customer.
 *
 * <p>The floors are tested here too. PRD §5.2: PHONE_OTP is always first, mandatory and not
 * disableable; BRANCH_DETAILS is mandatory for every application.
 */
class ModuleConfigValidationTest {

    private static List<ModuleConfig> soundConfig() {
        List<ModuleConfig> modules = new ArrayList<>();
        modules.add(ModuleConfig.enabled(StepType.PHONE_OTP, 0));
        modules.add(new ModuleConfig(StepType.ID_VERIFICATION, true, true, 1,
                List.of(StepType.PHONE_OTP), null));
        modules.add(new ModuleConfig(StepType.LIVENESS, true, true, 2,
                List.of(StepType.PHONE_OTP), null));
        modules.add(new ModuleConfig(StepType.FACE_MATCH, true, true, 3,
                List.of(StepType.LIVENESS, StepType.ID_VERIFICATION), null));
        modules.add(ModuleConfig.optional(StepType.QUESTIONNAIRE, 4));
        modules.add(ModuleConfig.enabled(StepType.BRANCH_DETAILS, 5));
        return modules;
    }

    @Test
    @DisplayName("a sound config validates clean")
    void soundConfigValidates() {
        ModuleConfig.ValidationResult result = ModuleConfig.validate(soundConfig());

        assertTrue(result.isValid(), "violations: " + result.violations());
    }

    @Test
    @DisplayName("a dependency that runs after the step that needs it is rejected")
    void outOfOrderDependencyIsRejected() {
        // FACE_MATCH at position 1, LIVENESS at position 2. The dependency runs later.
        List<ModuleConfig> modules = new ArrayList<>();
        modules.add(ModuleConfig.enabled(StepType.PHONE_OTP, 0));
        modules.add(new ModuleConfig(StepType.FACE_MATCH, true, true, 1,
                List.of(StepType.LIVENESS), null));
        modules.add(ModuleConfig.enabled(StepType.LIVENESS, 2));
        modules.add(ModuleConfig.enabled(StepType.BRANCH_DETAILS, 3));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("FACE_MATCH") && v.contains("LIVENESS")),
                "expected a FACE_MATCH/LIVENESS ordering violation, got: "
                        + result.violations());
    }

    @Test
    @DisplayName("a dependency on a step that is not configured is rejected")
    void missingDependencyIsRejected() {
        List<ModuleConfig> modules = new ArrayList<>();
        modules.add(ModuleConfig.enabled(StepType.PHONE_OTP, 0));
        modules.add(new ModuleConfig(StepType.ID_VERIFICATION, true, true, 1,
                List.of(StepType.PHONE_OTP, StepType.LIVENESS), null));
        modules.add(ModuleConfig.enabled(StepType.BRANCH_DETAILS, 2));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("LIVENESS") && v.contains("not configured")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("a dependency on a disabled step is rejected — the prerequisite can never pass")
    void disabledDependencyIsRejected() {
        List<ModuleConfig> modules = new ArrayList<>();
        modules.add(ModuleConfig.enabled(StepType.PHONE_OTP, 0));
        modules.add(ModuleConfig.disabled(StepType.LIVENESS, 1));
        modules.add(new ModuleConfig(StepType.FACE_MATCH, true, true, 2,
                List.of(StepType.LIVENESS), null));
        modules.add(ModuleConfig.enabled(StepType.BRANCH_DETAILS, 3));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("disabled")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("a dependency cycle is rejected")
    void dependencyCycleIsRejected() {
        List<ModuleConfig> modules = new ArrayList<>();
        modules.add(ModuleConfig.enabled(StepType.PHONE_OTP, 0));
        modules.add(new ModuleConfig(StepType.ID_VERIFICATION, true, true, 1,
                List.of(StepType.FACE_MATCH), null));
        modules.add(new ModuleConfig(StepType.FACE_MATCH, true, true, 2,
                List.of(StepType.ID_VERIFICATION), null));
        modules.add(ModuleConfig.enabled(StepType.BRANCH_DETAILS, 3));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream().anyMatch(v -> v.contains("cycle")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("a self-dependency is rejected")
    void selfDependencyIsRejected() {
        List<ModuleConfig> modules = new ArrayList<>();
        modules.add(ModuleConfig.enabled(StepType.PHONE_OTP, 0));
        modules.add(new ModuleConfig(StepType.LIVENESS, true, true, 1,
                List.of(StepType.LIVENESS), null));
        modules.add(ModuleConfig.enabled(StepType.BRANCH_DETAILS, 2));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream().anyMatch(v -> v.contains("depends on itself")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("PHONE_OTP cannot be disabled")
    void phoneOtpCannotBeDisabled() {
        List<ModuleConfig> modules = soundConfig();
        modules.set(0, ModuleConfig.disabled(StepType.PHONE_OTP, 0));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("PHONE_OTP") && v.contains("cannot be disabled")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("PHONE_OTP cannot be optional")
    void phoneOtpCannotBeOptional() {
        List<ModuleConfig> modules = soundConfig();
        modules.set(0, ModuleConfig.optional(StepType.PHONE_OTP, 0));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("PHONE_OTP") && v.contains("cannot be optional")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("PHONE_OTP must be at position 0")
    void phoneOtpMustBeFirst() {
        List<ModuleConfig> modules = soundConfig();
        modules.set(0, ModuleConfig.enabled(StepType.PHONE_OTP, 2));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("must be at position 0")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("PHONE_OTP must be configured at all")
    void phoneOtpMustBePresent() {
        List<ModuleConfig> modules = soundConfig();
        modules.remove(0);

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("PHONE_OTP is not configured")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("BRANCH_DETAILS cannot be optional")
    void branchDetailsCannotBeOptional() {
        List<ModuleConfig> modules = soundConfig();
        modules.set(modules.size() - 1, ModuleConfig.optional(StepType.BRANCH_DETAILS, 5));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("BRANCH_DETAILS") && v.contains("cannot be optional")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("BRANCH_DETAILS must be configured at all")
    void branchDetailsMustBePresent() {
        List<ModuleConfig> modules = soundConfig();
        modules.remove(modules.size() - 1);

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("BRANCH_DETAILS is not configured")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("two modules for the same step type are rejected")
    void duplicateStepTypeIsRejected() {
        List<ModuleConfig> modules = soundConfig();
        modules.add(ModuleConfig.optional(StepType.QUESTIONNAIRE, 6));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("duplicate module for step type")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("two modules at the same position are rejected — the order would be ambiguous")
    void duplicatePositionIsRejected() {
        List<ModuleConfig> modules = soundConfig();
        modules.add(ModuleConfig.optional(StepType.EMAIL_OTP, 5));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream()
                        .anyMatch(v -> v.contains("duplicate position")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("a module with no position is rejected")
    void missingPositionIsRejected() {
        List<ModuleConfig> modules = soundConfig();
        modules.set(1, new ModuleConfig(StepType.ID_VERIFICATION, true, true, null,
                List.of(StepType.PHONE_OTP), null));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().stream().anyMatch(v -> v.contains("has no position")),
                "violations: " + result.violations());
    }

    @Test
    @DisplayName("requireValid throws on an unsound config")
    void requireValidThrows() {
        List<ModuleConfig> modules = soundConfig();
        modules.set(0, ModuleConfig.disabled(StepType.PHONE_OTP, 0));

        IllegalArgumentException thrown = assertThrows(
                IllegalArgumentException.class, () -> ModuleConfig.requireValid(modules));

        assertTrue(thrown.getMessage().contains("invalid module configuration"));
    }

    @Test
    @DisplayName("requireValid passes on a sound config")
    void requireValidPasses() {
        ModuleConfig.requireValid(soundConfig());
    }

    @Test
    @DisplayName("every violation is reported at once, not one per round trip")
    void everyViolationIsReportedTogether() {
        List<ModuleConfig> modules = new ArrayList<>();
        // No PHONE_OTP, no BRANCH_DETAILS, a bad order, a missing dependency and a cycle.
        modules.add(new ModuleConfig(StepType.FACE_MATCH, true, true, 0,
                List.of(StepType.LIVENESS), null));
        modules.add(new ModuleConfig(StepType.LIVENESS, true, true, 1,
                List.of(StepType.FACE_MATCH), null));

        ModuleConfig.ValidationResult result = ModuleConfig.validate(modules);

        assertFalse(result.isValid());
        assertTrue(result.violations().size() >= 4,
                "a publish-time API should show the author every problem at once, got: "
                        + result.violations());
    }

    @Test
    @DisplayName("the violations are in a stable order")
    void violationsAreStablyOrdered() {
        List<ModuleConfig> modules = soundConfig();
        modules.set(0, ModuleConfig.disabled(StepType.PHONE_OTP, 0));

        ModuleConfig.ValidationResult first = ModuleConfig.validate(modules);
        ModuleConfig.ValidationResult second = ModuleConfig.validate(modules);

        assertEquals(first.violations(), second.violations(),
                "the same config must always produce the same violations, in the same order");
    }

    @Test
    @DisplayName("the failure policy is looked up by name and defaults to RETRY")
    void failurePolicyLookup() {
        assertEquals(ModuleConfig.FailurePolicy.RETRY,
                ModuleConfig.optional(StepType.QUESTIONNAIRE, 4).failurePolicyOrDefault());
        assertEquals(ModuleConfig.FailurePolicy.SKIP,
                new ModuleConfig(StepType.E_SIGNATURE, true, false, 5, List.of(), "SKIP")
                        .failurePolicyOrNull());
    }

    @Test
    @DisplayName("an unrecognised failure policy returns null, it does not throw")
    void unknownFailurePolicyReturnsNull() {
        // The failurePolicy on the wire is a free-form string, so a config version from a
        // later release can carry a policy this version has never heard of. A lookup that
        // threw would crash a customer's journey over a string.
        ModuleConfig module = new ModuleConfig(
                StepType.EMAIL_OTP, true, false, 7, List.of(), "A_POLICY_FROM_THE_FUTURE");

        assertNull(module.failurePolicyOrNull());
    }

    @Test
    @DisplayName("an unrecognised failure policy falls back to RETRY, the safe default")
    void unknownFailurePolicyFallsBackToRetry() {
        // RETRY is the policy that lets the customer try again. It does not end their
        // journey, so it is the one that does least harm when the real policy is unknown.
        ModuleConfig module = new ModuleConfig(
                StepType.EMAIL_OTP, true, false, 7, List.of(), "A_POLICY_FROM_THE_FUTURE");

        assertEquals(ModuleConfig.FailurePolicy.RETRY, module.failurePolicyOrDefault());
    }

    @Test
    @DisplayName("a module with no failure policy at all also returns null and defaults to RETRY")
    void absentFailurePolicyIsNullAndDefaultsToRetry() {
        ModuleConfig module = ModuleConfig.enabled(StepType.PHONE_OTP, 0);

        assertNull(module.failurePolicyOrNull());
        assertEquals(ModuleConfig.FailurePolicy.RETRY, module.failurePolicyOrDefault());
    }
}
