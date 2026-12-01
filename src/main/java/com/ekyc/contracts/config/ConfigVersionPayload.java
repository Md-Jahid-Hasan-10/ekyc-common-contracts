package com.ekyc.contracts.config;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The snapshot a session pins.
 *
 * <p>Canonical source: PRD §7.1 and §7.2, MASTER.md task 2.8.
 *
 * <h2>Why one version and not three</h2>
 *
 * <p>PRD §7.1: *"A single {@code config_version} covers workflow (step order, enabled modules,
 * required/optional), risk configuration, and questionnaire references. It is snapshotted as a
 * JSON payload when a session is created, and the session pins its version."*
 *
 * <p>The reason is stated in the PRD itself: a customer resuming three days later must use the
 * step order, thresholds and questionnaire they started with. Three separately versioned
 * concepts would let a session combine a step order from version 4 with thresholds from
 * version 7 and a questionnaire from version 5 — three version streams, one inconsistent
 * combination, and no way to reproduce it later.
 *
 * <p>One version makes the snapshot self-consistent by construction (HLD §15.6).
 *
 * <h2>What "pinned" means</h2>
 *
 * <p>PRD §7.1's table:
 *
 * <ul>
 *   <li>new session — uses the currently active version;</li>
 *   <li>in-progress session — retains the version it started with;</li>
 *   <li>existing application — retains the version used for its assessment;</li>
 *   <li>history — full history retained for audit and reproducibility.</li>
 * </ul>
 *
 * <p>So this payload is <strong>immutable once published</strong> (PRD §7.2: *"Every published
 * version is immutable and auditable"*), and publishing it is atomic — the new version becomes
 * active for new sessions while in-flight sessions are untouched.
 *
 * <h2>The order of {@code modules}</h2>
 *
 * <p>The list is carried in execution order, but the order is <strong>not</strong> the source
 * of truth about what may run when — {@code dependsOn} is. See {@link ModuleConfig}. A config
 * whose list order contradicts its dependency graph is unsound, and
 * {@link #validate()} says so.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ConfigVersionPayload(int version,
                                   List<ModuleConfig> modules,
                                   RiskConfig risk,
                                   QuestionnaireRef questionnaire) {

    public ConfigVersionPayload {
        if (version < 1) {
            throw new IllegalArgumentException("config version must be 1 or greater, was: "
                    + version);
        }
        modules = List.copyOf(Objects.requireNonNull(modules, "modules are required"));
    }

    /**
     * The enabled modules, in execution order.
     *
     * <p>Kept off the wire format — it is a derived view, not a field. The wire format carries
     * every module, enabled or not, so that enabling one later does not need a new field.
     */
    public List<ModuleConfig> enabledModules() {
        List<ModuleConfig> enabled = new ArrayList<>();
        for (ModuleConfig module : modules) {
            if (module.enabled()) {
                enabled.add(module);
            }
        }
        enabled.sort(Comparator.comparingInt(module ->
                module.position() == null ? Integer.MAX_VALUE : module.position()));
        return List.copyOf(enabled);
    }

    /**
     * The configuration for one step, or {@code null} if that step is not configured.
     */
    public ModuleConfig moduleFor(com.ekyc.contracts.domain.StepType stepType) {
        for (ModuleConfig module : modules) {
            if (module.stepType() == stepType) {
                return module;
            }
        }
        return null;
    }

    /**
     * Checks this payload against itself.
     *
     * <p>Delegates to {@link ModuleConfig#validate(List)}, which owns the dependency rule.
     * The payload's own job is to be one coherent snapshot — the ordering, the dependency
     * graph and the floors all have to hold together.
     */
    public ModuleConfig.ValidationResult validate() {
        return ModuleConfig.validate(modules);
    }

    /**
     * Checks this payload and throws if it is unsound.
     *
     * @throws IllegalArgumentException listing every violation
     */
    public void requireValid() {
        ModuleConfig.requireValid(modules);
    }
}
