package com.learn.redis.support;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NamesTest {

    @Test
    void acceptsAReadableKeyFragment() {
        assertEquals("page-views", Names.safe("page-views"));
    }

    @Test
    void rejectsSpacesInKeyFragments() {
        assertThrows(ResponseStatusException.class, () -> Names.safe("page views"));
    }

    @Test
    void rejectsKeysOutsideTheLab() {
        assertThrows(ResponseStatusException.class, () -> Names.labKey("user:42"));
    }
}
