package com.ekyc.contracts.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link PageMeta} tells the client how many pages there are without walking them.
 */
class PageMetaTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @Test
    @DisplayName("holds the page, the size and the total")
    void holdsPageSizeAndTotal() {
        PageMeta meta = new PageMeta(0, 20, 137);

        assertEquals(0, meta.page());
        assertEquals(20, meta.size());
        assertEquals(137L, meta.total());
    }

    @Test
    @DisplayName("totalPages rounds up — a partial last page still counts")
    void totalPagesRoundsUp() {
        assertEquals(7, new PageMeta(0, 20, 137).totalPages());
        assertEquals(1, new PageMeta(0, 20, 20).totalPages());
        assertEquals(2, new PageMeta(0, 20, 21).totalPages());
    }

    @Test
    @DisplayName("an empty result has zero pages")
    void emptyResultHasZeroPages() {
        assertEquals(0, new PageMeta(0, 20, 0).totalPages());
    }

    @Test
    @DisplayName("hasNext is true until the last page")
    void hasNextUntilTheLastPage() {
        assertTrue(new PageMeta(0, 20, 137).hasNext());
        assertTrue(new PageMeta(5, 20, 137).hasNext());
        assertFalse(new PageMeta(6, 20, 137).hasNext());
        assertFalse(new PageMeta(0, 20, 20).hasNext());
        assertFalse(new PageMeta(0, 20, 0).hasNext());
    }

    @Test
    @DisplayName("serialises with exactly the 3 fields")
    void serialisesWithThreeFields() throws Exception {
        JsonNode json = MAPPER.readTree(MAPPER.writeValueAsString(new PageMeta(2, 20, 137)));

        Set<String> names = new java.util.LinkedHashSet<>();
        json.fieldNames().forEachRemaining(names::add);

        assertEquals(Set.of("page", "size", "total"), names);
        assertEquals(2, json.get("page").asInt());
        assertEquals(20, json.get("size").asInt());
        assertEquals(137, json.get("total").asLong());
    }

    @Test
    @DisplayName("round-trips through deserialisation")
    void roundTrips() throws Exception {
        PageMeta meta = new PageMeta(2, 20, 137);

        PageMeta back = MAPPER.readValue(MAPPER.writeValueAsString(meta), PageMeta.class);

        assertEquals(meta, back);
    }
}
