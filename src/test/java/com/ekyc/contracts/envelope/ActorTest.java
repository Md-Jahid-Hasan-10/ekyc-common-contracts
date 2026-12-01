package com.ekyc.contracts.envelope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link Actor} is a record of exactly two fields. It is deliberately not richer — see the
 * class javadoc and decision D18.
 */
class ActorTest {

    @Test
    @DisplayName("holds a type and an id")
    void holdsTypeAndId() {
        Actor actor = new Actor(ActorType.USER, "user-42");

        assertEquals(ActorType.USER, actor.type());
        assertEquals("user-42", actor.id());
    }

    @Test
    @DisplayName("is a value type — two actors with the same fields are equal")
    void isAValueType() {
        Actor a = new Actor(ActorType.SERVICE, "ekyc-worker");
        Actor b = new Actor(ActorType.SERVICE, "ekyc-worker");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    @DisplayName("a user actor and a service actor with the same id are not equal")
    void actorTypeIsPartOfIdentity() {
        Actor user = new Actor(ActorType.USER, "x-1");
        Actor service = new Actor(ActorType.SERVICE, "x-1");

        assertNotEquals(user, service);
    }
}
