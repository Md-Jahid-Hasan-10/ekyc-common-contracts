package com.ekyc.contracts.config;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ekyc.contracts.domain.StepType;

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
 *
 * <h2>The per-step configuration</h2>
 *
 * <p>{@link #modules} says which steps run, in what order, and whether they are required.
 * It does not say what the step <em>asks</em>. The branch step needs to know whether the
 * customer chooses a branch or the bank assigns one, and which branches exist; the
 * questionnaire step needs the bank's questions and their rules. A bank that publishes a
 * config with eleven branches and a bank that publishes one with three are different
 * products, and the customer sees the difference on their phone.
 *
 * <p>So the configuration lives in {@link #stepConfig}, keyed by step type — a step's
 * configuration is found by naming the step and nothing else is consulted.
 *
 * <p><strong>WHY IT IS A FREE-FORM MAP AND NOT A TYPED RECORD PER STEP.</strong> The
 * contents are the tenant's, and the tenant's product decides what a step asks. A typed
 * {@code BranchConfig} and a typed {@code QuestionnaireConfig} would put two very
 * different schemas in this library, and the next step a bank invents would need a new
 * record here before a single customer could use it. A free-form map keeps the contract
 * library free of product decisions it is not the owner of, and the payload stays
 * <strong>one</strong> pinned snapshot — the same reason the per-step configuration is
 * part of the payload rather than a table of its own with its own versioning.
 *
 * <p><strong>IT IS PART OF THE PINNED SNAPSHOT, AND THAT IS THE POINT.</strong> A session
 * that started under version 4 must still be rendered under version 4's branches, three
 * days later, because that is the journey the customer began. Reading the currently
 * published version instead would let a config publish change the questions under a
 * customer who is halfway through answering the old ones.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ConfigVersionPayload(int version,
                                   List<ModuleConfig> modules,
                                   RiskConfig risk,
                                   QuestionnaireRef questionnaire,
                                   Map<StepType, Map<String, Object>> stepConfig) {

    public ConfigVersionPayload {
        if (version < 1) {
            throw new IllegalArgumentException("config version must be 1 or greater, was: "
                    + version);
        }
        modules = List.copyOf(Objects.requireNonNull(modules, "modules are required"));
        stepConfig = copyStepConfig(stepConfig);
    }

    /**
     * A payload with no per-step configuration.
     *
     * <p>Kept so the four-field construction stays readable — the common case is a config
     * that configures the FLOW (which steps, in what order) and nothing else.
     */
    public ConfigVersionPayload(int version,
                                 List<ModuleConfig> modules,
                                 RiskConfig risk,
                                 QuestionnaireRef questionnaire) {
        this(version, modules, risk, questionnaire, Map.of());
    }

    /**
     * Copies the per-step configuration defensively.
     *
     * <p><strong>WHY THE INNER MAPS ARE COPIED AND NOT JUST WRAPPED.</strong> The inner map
     * is the tenant's own JSON, deserialised into a mutable map. A record is supposed to be
     * immutable, and a caller that holds a reference to the inner map could still change it
     * after the payload is constructed — which would mean the pinned snapshot the session
     * captured is not the snapshot the payload holds.
     */
    private static Map<StepType, Map<String, Object>> copyStepConfig(
            Map<StepType, Map<String, Object>> stepConfig) {
        if (stepConfig == null || stepConfig.isEmpty()) {
            return Map.of();
        }
        Map<StepType, Map<String, Object>> copied = new LinkedHashMap<>();
        for (Map.Entry<StepType, Map<String, Object>> entry : stepConfig.entrySet()) {
            Objects.requireNonNull(entry.getKey(), "a step type in stepConfig must not be null");
            copied.put(entry.getKey(), entry.getValue() == null
                    ? Map.of()
                    : Map.copyOf(entry.getValue()));
        }
        return Map.copyOf(copied);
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
     * The per-step configuration for one step, or an empty map if it has none.
     *
     * <p><strong>AN UNCONFIGURED STEP IS AN EMPTY MAP, NOT AN ERROR.</strong> A step with
     * no configuration is a step that asks nothing the customer has to choose — the client
     * renders it without any options. Throwing would mean a bank that configures the flow
     * but not the steps' contents cannot publish a working config, and the failure would
     * surface as a publish-time refusal for something that is perfectly valid.
     */
    public Map<String, Object> stepConfigFor(StepType stepType) {
        Map<String, Object> config = stepConfig.get(stepType);
        return config == null ? Map.of() : config;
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
