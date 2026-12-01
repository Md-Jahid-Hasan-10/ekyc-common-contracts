package com.ekyc.contracts.envelope;

/**
 * Who caused an event.
 *
 * <p>A record of exactly two fields: the type of actor, and that actor's id.
 *
 * <p>It is deliberately <em>not</em> richer than this. It does not carry a role, a name, an
 * email or a bank. The role travels on the event payload where the consumer that cares about
 * it can read it; the rest are tenant data that does not belong in a shared, cross-deployable
 * vocabulary type.
 *
 * @param type the kind of actor — see {@link ActorType}
 * @param id   the actor's identifier. For a {@code USER} this is the customer or staff
 *             member's id; for a {@code SERVICE} the service name; for a {@code SYSTEM} the
 *             rule or job that acted
 */
public record Actor(ActorType type, String id) {
}
