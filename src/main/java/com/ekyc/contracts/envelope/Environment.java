package com.ekyc.contracts.envelope;

/**
 * Which environment an event happened in.
 *
 * <p><strong>The value set is contract.</strong> {@code SANDBOX | PRODUCTION}, per the
 * canonical file inventory in {@code task-breakdown-v2.md} §19.1.
 *
 * <p>This is not decoration. The outbox row carries an {@code environment} column, and the
 * publisher uses it to make sure a sandbox event can never reach a production consumer (or
 * the reverse). A consumer that ignores it will eventually process a sandbox event against
 * production data.
 */
public enum Environment {

    /** Test environment. Events here never reach production consumers. */
    SANDBOX,

    /** Live environment, serving real banks and real customers. */
    PRODUCTION
}
