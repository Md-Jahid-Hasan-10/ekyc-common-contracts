package com.ekyc.contracts.domain;

/**
 * How the branch is chosen for an application.
 *
 * <p>Canonical source: PRD §5 and §8 — the branch is a mandatory step for every
 * application, but who chooses it is the bank's configuration.
 *
 * <p>The branch matters because it decides which queue a case lands in under
 * {@link ReviewModel#MAKER_CHECKER_BRANCH}, and it is bound at session creation and
 * immutable after that — under {@code BANK_FIXED} the rule is explicit: *"No changing
 * branch after session creation"*.
 *
 * <p>The value set is contract.
 */
public enum BranchSelectionMode {

    /**
     * The bank supplies the branch code at session creation. The customer never sees a
     * branch list.
     *
     * <p>The branch is immutable. Under this mode the {@code BRANCH_DETAILS} step is
     * <strong>server-populated</strong>, not customer-executed — the step registry supports
     * server-side population for exactly this case.
     */
    BANK_FIXED,

    /**
     * The customer picks from all the tenant's branches.
     *
     * <p>The customer may override a branch the bank supplied.
     */
    CUSTOMER_SELECT,

    /**
     * The customer picks from a shortlist the bank supplies.
     *
     * <p>The shortlist is the tenant's configuration, so the customer chooses among a
     * limited set rather than among every branch.
     */
    CUSTOMER_SELECT_WITHIN_SHORTLIST
}
