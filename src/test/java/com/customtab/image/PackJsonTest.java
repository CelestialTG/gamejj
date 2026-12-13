package com.customtab.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PackJsonTest {

    @Test
    void packMetaIsValidJsonShape() {
        String meta = PackJson.packMeta(1);

        assertTrue(meta.contains("\"pack_format\": 34"));
        assertTrue(meta.contains("supported_formats"));
    }

    @Test
    void bitmapProviderEmitsEscapedCodePoints() {
        String json = PackJson.bitmapProvider("customtab:font/logo.png", 0, 16,
                List.of(List.of(0xE000, 0xE001)));

        // PUA characters must be unicode-escaped so the file survives any encoding.
        String escaped = "\\u" + "e000";
        assertTrue(json.contains(escaped), json);
        assertTrue(json.contains("\"height\": 16"), json);
        assertTrue(json.contains("\"type\": \"bitmap\""), json);
    }

    @Test
    void multiRowProviderHasNoTrailingComma() {
        String json = PackJson.bitmapProvider("customtab:font/a.png", 0, 16,
                List.of(List.of(0xE000), List.of(0xE001)));

        assertTrue(!json.contains("]\n    },\n  ]"), "no trailing comma before closing bracket");
    }

    @Test
    void jsonEscapesQuotesAndBackslashes() {
        assertEquals("\"a\\\\b\\\"c\"", PackJson.toJson("a\\b\"c"));
    }

    @Test
    void jsonRejectsUnknownTypes() {
        assertThrows(IllegalArgumentException.class, () -> PackJson.toJson(new Object()));
    }
}
