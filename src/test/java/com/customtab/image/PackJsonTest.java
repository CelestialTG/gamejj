package com.customtab.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class PackJsonTest {

    @Test
    void packMetaIsValidJsonShape() {
        String meta = PackJson.packMeta(1);

        assertTrue(meta.contains("\"pack_format\": 34"));
        assertTrue(meta.contains("supported_formats"));
    }

    @Test
    void providerKeepsKeyOrder() {
        Map<String, Object> provider = PackJson.provider("customtab:font/logo_0.png", 0, 16,
                List.of(List.of(0xE000, 0xE001)));

        assertEquals(List.of("type", "file", "ascent", "height", "chars"), List.copyOf(provider.keySet()));
    }

    @Test
    void fontEscapesCodePointsAndHasNoTrailingComma() {
        String json = PackJson.font(List.of(
                PackJson.provider("customtab:font/a_0.png", 0, 16, List.of(List.of(0xE000))),
                PackJson.provider("customtab:font/b_1.png", 0, 16, List.of(List.of(0xE001)))));

        String escaped = "\\u" + "e000";
        assertTrue(json.contains(escaped), json);
        assertFalse(json.contains("},\n  ]"), "no trailing comma before closing bracket");
        assertTrue(json.trim().endsWith("}"));
    }

    @Test
    void multiRowCharsMirrorAtlasRows() {
        String json = PackJson.font(List.of(
                PackJson.provider("customtab:font/wide_0.png", 0, 16,
                        List.of(List.of(0xE000, 0xE001), List.of(0xE002)))));

        // Two rows => two nested arrays in chars
        int rowArrays = json.split("\\[").length - 1;
        assertTrue(rowArrays >= 3, "expected nested arrays, got " + json);
        assertTrue(json.contains("\"\uE002\""), "second row must contain its code point");
    }

    @Test
    void jsonEscapesQuotesAndBackslashes() {
        assertEquals("\"a\\\\b\\\"c\"", PackJson.toJson("a\\b\"c"));
    }

    @Test
    void jsonRejectsUnknownTypes() {
        assertThrows(IllegalArgumentException.class, () -> PackJson.toJson(new Object()));
    }

    @Test
    void providerRejectsEmptyRows() {
        assertThrows(IllegalArgumentException.class,
                () -> PackJson.provider("customtab:font/x.png", 0, 16, List.of()));
    }
}
