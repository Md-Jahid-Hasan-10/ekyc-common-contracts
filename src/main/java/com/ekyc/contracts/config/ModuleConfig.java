package com.ekyc.contracts.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.ekyc.contracts.domain.StepType;

/**
 * One step in a tenant's configured flow.
 *
 * <p>Canonical source: PRD §5.2 (step order and dependencies) and MASTER.md task 2.8.
 *
 * <p>This is the row of {@code module_config} that MASTER.md task 4.13 lays out:
 *
 * <pre>
 * module_config: step_type, enabled, required, position, depends_on, failure_policy
 * </pre>
 *
 * <h2>The order is a dependency graph, not a sort key</h2>
 *
 * <p>{@code position} says where the step sits in the flow. {@code dependsOn} says what must
 * have passed first. PRD §5.2 gives the dependency table:
 *
 * <pre>
 * PHONE_OTP          requires none
 * ID_VERIFICATION    requires PHONE_OTP
 * LIVENESS           requires PHONE_OTP
 * FACE_MATCH         requires LIVENESS and ID_VERIFICATION
 * QUESTIONNAIRE      requires none
 * PROOF_OF_ADDRESS   requires none      (stub in V1)
 * E_SIGNATURE        requires none      (stub in V1)
 * EMAIL_OTP          requires none
 * BRANCH_DETAILS     requires none
 * </pre>
 *
 * <p>So a step may appear at a position that does not agree with its prerequisites, and that is
 * <strong>not</strong> a configuration the platform can honour — the API refuses out-of-order
 * steps (PRD §5.2), so a config that puts FACE_MATCH before LIVENESS produces a flow that
 * dead-ends. MASTER.md task 4.14 is where such a config is rejected at publish time; the
 * check that does the rejecting lives here, in {@link #validateOrder}, so that the rule is
 * written down once and cannot drift between the publisher and the runtime.
 *
 * <h2>The floors are not configurable</h2>
 *
 * <p>PRD §5.2: {@code PHONE_OTP} is <strong>always first, mandatory, not disableable</strong>.
 * {@code BRANCH_DETAILS} is mandatory for every application. These are floors, in the same
 * sense as MASTER.md §3's policy floors, and they are checked here rather than left to each
 * caller to remember.
 */
public record ModuleConfig(StepType stepType,
                            boolean enabled,
                            boolean required,
                            Integer position,
                            List<StepType> dependsOn,
                            String failurePolicy) {

    /**
     * PRD §5.2: PHONE_OTP is always first, mandatory and not disableable.
     */
    public static final StepType ALWAYS_FIRST = StepType.PHONE_OTP;

    /**
     * PRD §5.2: BRANCH_DETAILS is mandatory for every application.
     */
    public static final StepType ALWAYS_REQUIRED = StepType.BRANCH_DETAILS;

    public ModuleConfig {
        Objects.requireNonNull(stepType, "stepType is required");
        dependsOn = dependsOn == null
                ? List.of()
                : List.copyOf(dependsOn);
    }

    // ---------------------------------------------------------------------
    // Factories
    // ---------------------------------------------------------------------

    /**
     * A step that runs, is required, has no prerequisites and no failure policy.
     */
    public static ModuleConfig enabled(StepType stepType, int position) {
        return new ModuleConfig(stepType, true, true, position, List.of(), null);
    }

    /**
     * A step that runs, is not required, has no prerequisites and no failure policy.
     */
    public static ModuleConfig optional(StepType stepType, int position) {
        return new ModuleConfig(stepType, true, false, position, List.of(), null);
    }

    /**
     * A step that does not run at all, at the given position.
     *
     * <p>A disabled step keeps its position so that enabling it later does not silently
     * reorder the flow around it.
     */
    public static ModuleConfig disabled(StepType stepType, int position) {
        return new ModuleConfig(stepType, false, false, position, List.of(), null);
    }

    /**
     * A step with prerequisites.
     */
    public static ModuleConfig withDependencies(StepType stepType, boolean required, int position,
                                                List<StepType> dependsOn) {
        return new ModuleConfig(stepType, true, required, position, dependsOn, null);
    }

    // ---------------------------------------------------------------------
    // The failure policy
    // ---------------------------------------------------------------------

    /**
     * What happens when a required step fails.
     *
     * <p>PRD §8.2: *"A failed required verification follows the configured failure policy and
     * is <strong>not</strong> automatically a Maker/Checker rejection."* The policy decides
     * whether the customer may retry, whether the session is abandoned, and so on — but the
     * rejection decision belongs to the review model, not to a step failing.
     */
    public enum FailurePolicy {

        /**
         * The customer may try again, up to the session's retry limit.
         *
         * <p>Beyond the limit, {@code STEP_RETRY_LIMIT_EXCEEDED} is the reason code (PRD §16.6).
         */
        RETRY,

        /**
         * The step fails and the session cannot continue on this path.
         */
        ABANDON,

        /**
         * The step failure does not block the flow — the step is treated as not completed.
         */
        SKIP
    }

    /**
     * The configured failure policy, or {@code null} if the step has none — or if the
     * configured value is not one this version knows.
     *
     * <p>Kept off the wire format — it is a lookup, not a field.
     *
     * <p><strong>An unrecognised policy returns {@code null}, it does not throw.</strong> The
     * {@code failurePolicy} on the wire is a free-form string, so a config version from a
     * later release can carry a policy this version has never heard of. A lookup that threw
     * would turn "a policy I do not recognise" into a crash in the middle of running a
     * customer's journey, which is exactly the wrong place to find out. The caller decides
     * what an unknown policy means; {@link #failurePolicyOrDefault()} is the one that picks
     * a safe fallback.
     */
    public FailurePolicy failurePolicyOrNull() {
        if (failurePolicy == null) {
            return null;
        }
        for (FailurePolicy policy : FailurePolicy.values()) {
            if (policy.name().equals(failurePolicy)) {
                return policy;
            }
        }
        return null;
    }

    /**
     * The configured failure policy, defaulting to {@link FailurePolicy#RETRY} when unset —
     * or when the configured value is not one this version knows.
     *
     * <p>{@code RETRY} is the safe default: it is the policy that lets the customer try
     * again, and it does not end their journey. A policy this version cannot interpret
     * should not be guessed at — it falls back to the one that does least harm.
     */
    public FailurePolicy failurePolicyOrDefault() {
        FailurePolicy policy = failurePolicyOrNull();
        return policy == null ? FailurePolicy.RETRY : policy;
    }

    // ---------------------------------------------------------------------
    // Validation
    // ---------------------------------------------------------------------

    /**
     * The outcome of checking a whole set of modules against each other.
     *
     * @param violations the problems found, in a stable order — empty when the config is sound
     */
    public record ValidationResult(List<String> violations) {

        public ValidationResult {
            violations = List.copyOf(violations);
        }

        public boolean isValid() {
            return violations.isEmpty();
        }
    }

    /**
     * Checks a set of modules against each other and returns every problem found.
     *
     * <p>This is the rule MASTER.md task 4.13's note describes: *"A config whose order
     * contradicts its {@code depends_on} must be rejected at publish time."*
     *
     * <p>The checks, in order:
     *
     * <ol>
     *   <li>two modules for the same step type;</li>
     *   <li>a module with no position, or a duplicate position — the order would be
     *       ambiguous;</li>
     *   <li>a dependency on a step that is not configured at all;</li>
     *   <li>a dependency on a step that is disabled — the prerequisite can never pass;</li>
     *   <li>a dependency that runs <em>after</em> the step that needs it — the flow
     *       dead-ends, because PRD §5.2's enforcement refuses out-of-order steps;</li>
     *   <li>a dependency cycle;</li>
     *   <li>the PRD §5.2 floors — PHONE_OTP enabled and required, BRANCH_DETAILS
     *       required.</li>
     * </ol>
     *
     * <p>Every violation is returned rather than thrown, so a publish-time API can show the
     * author all the problems at once instead of one per round trip.
     */
    public static ValidationResult validate(List<ModuleConfig> modules) {
        Objects.requireNonNull(modules, "modules are required");
        List<String> violations = new ArrayList<>();

        // -- 1. one module per step type ------------------------------------
        Map<StepType, ModuleConfig> byType = new HashMap<>();
        for (ModuleConfig module : modules) {
            ModuleConfig clash = byType.put(module.stepType(), module);
            if (clash != null) {
                violations.add("duplicate module for step type: " + module.stepType());
            }
        }

        // -- 2. positions present and unique --------------------------------
        Map<Integer, StepType> byPosition = new HashMap<>();
        for (ModuleConfig module : modules) {
            if (module.position() == null) {
                violations.add("module " + module.stepType() + " has no position");
                continue;
            }
            StepType clash = byPosition.put(module.position(), module.stepType());
            if (clash != null) {
                violations.add("duplicate position " + module.position() + " shared by "
                        + clash + " and " + module.stepType());
            }
        }

        // -- 3/4/5. dependencies --------------------------------------------
        for (ModuleConfig module : modules) {
            for (StepType dependency : module.dependsOn()) {
                if (dependency == module.stepType()) {
                    violations.add(module.stepType() + " depends on itself");
                    continue;
                }
                ModuleConfig prerequisite = byType.get(dependency);
                if (prerequisite == null) {
                    violations.add(module.stepType() + " depends on " + dependency
                            + ", which is not configured");
                    continue;
                }
                if (!prerequisite.enabled()) {
                    violations.add(module.stepType() + " depends on " + dependency
                            + ", which is disabled — the prerequisite can never pass");
                    continue;
                }
                Integer prerequisitePosition = prerequisite.position();
                Integer position = module.position();
                if (prerequisitePosition != null && position != null
                        && prerequisitePosition >= position) {
                    violations.add(module.stepType() + " at position " + position
                            + " depends on " + dependency + " at position "
                            + prerequisitePosition
                            + " — a dependency must run before the step that needs it");
                }
            }
        }

        // -- 6. cycles ------------------------------------------------------
        List<String> cycles = findCycles(modules, byType);
        violations.addAll(cycles);

        // -- 7. the PRD floors ----------------------------------------------
        ModuleConfig phoneOtp = byType.get(ALWAYS_FIRST);
        if (phoneOtp == null) {
            violations.add("PHONE_OTP is not configured — it is mandatory for every session");
        } else {
            if (!phoneOtp.enabled()) {
                violations.add("PHONE_OTP cannot be disabled (PRD 5.2)");
            }
            if (!phoneOtp.required()) {
                violations.add("PHONE_OTP cannot be optional (PRD 5.2)");
            }
            if (phoneOtp.position() != null && phoneOtp.position() != 0) {
                violations.add("PHONE_OTP must be at position 0 — it is always first (PRD 5.2)");
            }
        }

        ModuleConfig branchDetails = byType.get(ALWAYS_REQUIRED);
        if (branchDetails == null) {
            violations.add("BRANCH_DETAILS is not configured — it is mandatory for every "
                    + "application (PRD 5.2)");
        } else if (!branchDetails.required()) {
            violations.add("BRANCH_DETAILS cannot be optional — it is mandatory for every "
                    + "application (PRD 5.2)");
        }

        Collections.sort(violations);
        return new ValidationResult(violations);
    }

    /**
     * Checks a set of modules and throws if any of them are unsound.
     *
     * @throws IllegalArgumentException listing every violation
     */
    public static void requireValid(List<ModuleConfig> modules) {
        ValidationResult result = validate(modules);
        if (!result.isValid()) {
            throw new IllegalArgumentException(
                    "invalid module configuration: " + String.join("; ", result.violations()));
        }
    }

    /**
     * Finds dependency cycles.
     *
     * <p>A cycle means no step in it can ever run — each waits for the other. The engine never
     * gets that far: PRD §5.2's enforcement refuses out-of-order steps, so the customer sees a
     * step that refuses to open, with no explanation. Rejecting the config is kinder.
     */
    private static List<String> findCycles(List<ModuleConfig> modules,
                                           Map<StepType, ModuleConfig> byType) {
        List<String> violations = new ArrayList<>();
        Set<StepType> visiting = new HashSet<>();
        Set<StepType> done = new HashSet<>();

        for (ModuleConfig module : modules) {
            Set<StepType> path = new HashSet<>();
            findCycle(module.stepType(), byType, visiting, done, path, violations);
        }
        return violations;
    }

    private static boolean findCycle(StepType current,
                                     Map<StepType, ModuleConfig> byType,
                                     Set<StepType> visiting,
                                     Set<StepType> done,
                                     Set<StepType> path,
                                     List<String> violations) {
        if (done.contains(current)) {
            return false;
        }
        if (!visiting.add(current)) {
            violations.add("dependency cycle: " + renderCycle(path, current));
            return true;
        }
        path.add(current);

        ModuleConfig module = byType.get(current);
        boolean foundCycle = false;
        if (module != null) {
            for (StepType dependency : module.dependsOn()) {
                if (byType.containsKey(dependency)
                        && findCycle(dependency, byType, visiting, done, path, violations)) {
                    foundCycle = true;
                }
            }
        }

        path.remove(current);
        visiting.remove(current);
        if (!foundCycle) {
            done.add(current);
        }
        return foundCycle;
    }

    private static String renderCycle(Set<StepType> path, StepType repeated) {
        StringBuilder rendered = new StringBuilder();
        for (StepType step : path) {
            rendered.append(step).append(" -> ");
        }
        return rendered.append(repeated).toString();
    }
}
