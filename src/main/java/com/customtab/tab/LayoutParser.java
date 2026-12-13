package com.customtab.tab;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.customtab.config.TabConfigValidator;
import com.customtab.config.TabConfigValidator.Section;

/**
 * Pure parser for {@code tab/layout.yml}.
 *
 * <p>Shape:
 * <pre>
 * sorting: true            # apply group priority to the player-list order
 * worlds:
 *   lobby:                 # world name, or "*" for every world without its own entry
 *     header: { enabled: true, lines: [...] }
 *     footer: { ... }
 * </pre>
 *
 * <p>Each world may declare only a header, only a footer, or both. A world that declares nothing is
 * reported: it is almost always a typo in the world name, and silently doing nothing would hide it.
 */
public final class LayoutParser {

    private LayoutParser() {
    }

    public static Layout parse(Map<String, Object> raw) {
        List<String> problems = new java.util.ArrayList<>();
        boolean sorting = true;
        Object sortingRaw = raw.get("sorting");
        if (sortingRaw instanceof Boolean value) {
            sorting = value;
        } else if (sortingRaw != null) {
            problems.add("layout.sorting must be true or false");
        }

        Map<String, Layout.WorldOverride> worlds = new LinkedHashMap<>();
        Object worldsRaw = raw.get("worlds");
        if (worldsRaw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String world = String.valueOf(entry.getKey());
                if (!(entry.getValue() instanceof Map<?, ?> section)) {
                    problems.add("layout.worlds." + world + " must be a section");
                    continue;
                }
                Optional<Section> header = Optional.empty();
                Optional<Section> footer = Optional.empty();
                if (section.get("header") instanceof Map<?, ?> headerRaw) {
                    List<String> local = new java.util.ArrayList<>();
                    header = Optional.of(TabConfigValidator.parseSection(
                            toMap(headerRaw), "layout.worlds." + world + ".header", local));
                    problems.addAll(local);
                } else if (section.get("header") != null) {
                    problems.add("layout.worlds." + world + ".header must be a section");
                }
                if (section.get("footer") instanceof Map<?, ?> footerRaw) {
                    List<String> local = new java.util.ArrayList<>();
                    footer = Optional.of(TabConfigValidator.parseSection(
                            toMap(footerRaw), "layout.worlds." + world + ".footer", local));
                    problems.addAll(local);
                } else if (section.get("footer") != null) {
                    problems.add("layout.worlds." + world + ".footer must be a section");
                }
                if (header.isEmpty() && footer.isEmpty()) {
                    problems.add("layout.worlds." + world
                            + " declares neither header nor footer (typo in the world name?)");
                }
                worlds.put(world, new Layout.WorldOverride(header, footer));
            }
        } else if (worldsRaw != null) {
            problems.add("layout.worlds must be a section of world names");
        }

        if (!problems.isEmpty()) {
            throw new com.customtab.config.ConfigException(String.join("; ", problems));
        }
        return new Layout(worlds, sorting);
    }

    private static Map<String, Object> toMap(Map<?, ?> raw) {
        Map<String, Object> result = new LinkedHashMap<>();
        raw.forEach((key, value) -> result.put(String.valueOf(key), value));
        return result;
    }
}
