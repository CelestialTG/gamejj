package com.customtab.hosting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PackUrlTest {

    @Test
    void acceptsHttpAndHttps() {
        assertEquals("https://pack.example.com/customtab.zip",
                new PackUrl("https://pack.example.com/customtab.zip").toString());
        new PackUrl("http://localhost:8765/pack.zip");
    }

    @Test
    void rejectsNonHttpSchemes() {
        assertThrows(IllegalArgumentException.class, () -> new PackUrl("ftp://example.com/pack.zip"));
        assertThrows(IllegalArgumentException.class, () -> new PackUrl("file:///tmp/pack.zip"));
    }

    @Test
    void rejectsCredentialsAndFragments() {
        assertThrows(IllegalArgumentException.class, () -> new PackUrl("https://user:pass@example.com/p.zip"));
        assertThrows(IllegalArgumentException.class, () -> new PackUrl("https://example.com/p.zip#frag"));
    }

    @Test
    void rejectsRelativeUrl() {
        assertThrows(IllegalArgumentException.class, () -> new PackUrl("/pack.zip"));
    }
}
