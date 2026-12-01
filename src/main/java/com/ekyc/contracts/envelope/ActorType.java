package com.ekyc.contracts.envelope;

/**
 * Who caused an event.
 *
 * <p><strong>The value set is contract.</strong> It comes straight from the canonical file
 * inventory in {@code task-breakdown-v2.md} §19.1: {@code USER | SERVICE | SYSTEM}. Adding a
 * value is a breaking change to every consumer's switch statements — and both deployables
 * switch on this exhaustively.
 *
 * <p>Do <strong>not</strong> add {@code CUSTOMER} or {@code STAFF}. A customer is a
 * {@code USER} with a customer actor id; a bank reviewer is a {@code USER} with a different
 * actor id. The actor's <em>role</em> ({@code REVIEWER} / {@code MAKER} / {@code CHECKER})
 * travels on the event payload, not on this enum. See decision <strong>D18</strong> in
 * MASTER.md — an earlier draft proposed {@code CUSTOMER}/{@code STAFF} and it was rejected,
 * because it would have diverged from the source of truth for no gain.
 */
public enum ActorType {

    /** A human acting through the API: an end customer, a bank reviewer, a tenant admin. */
    USER,

    /** A machine acting on its own credentials: a worker, a scheduled job, a migration. */
    SERVICE,

    /** The platform itself, with no human behind it: an automatic rule, a timeout, a policy. */
    SYSTEM
}
