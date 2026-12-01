package com.ekyc.contracts.domain;

/**
 * The role a reviewer holds.
 *
 * <p>These are the roles that appear on a review decision. A bank's staff carry one or more
 * of them; which ones is the bank's configuration, and the four-eyes rule depends on it.
 *
 * <p><strong>The value set is contract.</strong> The role is written into the audit chain and
 * into the bank's webhook payload, and it is what the bank uses to enforce segregation of
 * duties on its own side.
 */
public enum ReviewRole {

    /**
     * Reviews a case in the maker queue — the first pair of eyes.
     *
     * <p>A maker may approve (moving the case to the checker queue) or reject.
     */
    MAKER,

    /**
     * Reviews a case in the checker queue — the second pair of eyes.
     *
     * <p>Under a four-eyes model the checker must be a <strong>different person</strong> from
     * the maker. That constraint is enforced by the workflow module, not by this enum.
     */
    CHECKER,

    /**
     * Manages one tenant: its users, roles, branches, module config, risk config, API keys,
     * webhook endpoints, notification switches, and audit read access.
     *
     * <p>A tenant admin may decide cases <em>only</em> if they also hold Maker or Checker.
     * Holding this role alone does not let someone approve a KYC.
     */
    TENANT_ADMIN,

    /**
     * Operates the platform across all tenants.
     *
     * <p>This role exists for platform-side operational work — support, incident response,
     * configuration. It is deliberately the most powerful role and the one a deployment must
     * provision the fewest of.
     */
    PLATFORM_ADMIN
}
