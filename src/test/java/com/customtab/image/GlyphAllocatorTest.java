package com.customtab.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class GlyphAllocatorTest {

    @Test
    void allocatesContiguousBlocks() {
        Map<String, Integer> images = new LinkedHashMap<>();
        images.put("logo", 3);
        images.put("icon", 1);

        Map<String, List<Integer>> codes = GlyphAllocator.allocate(images, GlyphAllocator.FIRST_CODE_POINT, 100);

        assertEquals(List.of(0xE000, 0xE001, 0xE002), codes.get("logo"));
        assertEquals(List.of(0xE003), codes.get("icon"));
    }

    @Test
    void allocationIsDeterministic() {
        Map<String, Integer> images = new LinkedHashMap<>();
        images.put("a", 2);
        images.put("b", 2);

        assertEquals(
                GlyphAllocator.allocate(images, GlyphAllocator.FIRST_CODE_POINT, 100),
                GlyphAllocator.allocate(images, GlyphAllocator.FIRST_CODE_POINT, 100));
    }

    @Test
    void respectsBudget() {
        Map<String, Integer> images = new LinkedHashMap<>();
        images.put("big", 50);
        images.put("small", 10);

        // 'big' alone fits (50 <= 55); 'small' would overflow the total, which must be reported.
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> GlyphAllocator.allocate(images, GlyphAllocator.FIRST_CODE_POINT, 55));

        assertTrue(e.getMessage().contains("glyph budget exceeded"), e.getMessage());
        assertTrue(e.getMessage().contains("small"), e.getMessage());
    }

    @Test
    void rejectsFirstCodeOutsidePua() {
        assertThrows(IllegalArgumentException.class,
                () -> GlyphAllocator.allocate(Map.of("a", 1), 0x41, 10));
    }

    @Test
    void characterEncodesCodePoint() {
        assertEquals("\uE000", GlyphAllocator.character(0xE000));
    }

    @Test
    void remainingCountsFreeSpace() {
        assertEquals(100 - 7, GlyphAllocator.remaining(GlyphAllocator.FIRST_CODE_POINT + 7, 100));
    }
}
