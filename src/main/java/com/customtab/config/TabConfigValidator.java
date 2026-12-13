package com.customtab.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.customtab.render.LineTemplate;
import com.customtab.render.MiniMessages;
import com.customtab.tab.Group;

/**
 * Pure validation/parsing of the {@code tab/} configuration files.
 *
 * <p>Each file is validated independently and contributes to one {@link TabConfig} snapshot.
 * Line lists are compiled here, once, so runtime rendering never parses raw YAML strings.
 */
public final class TabConfigValidator {

    private TabConfigValidator() {
    }

    /**
     * @param header raw {@code tab/header.yml}
     * @param footer raw {@code tab/footer.yml}
     * @param groups raw {@code tab/groups.yml}
     * @return validated snapshot
     * @throws ConfigException with every problem joined
     */
    public static TabConfig parse(Map<String, Object> header, Map<String, Object> footer,
                                  Map<String, Object> groups) {
        List<String> problems = new ArrayList<>();

        Section headerSection = parseSection(header, "header", problems);
        Section footerSection = parseSection(footer, "footer", problems);
        Map<String, Group> groupMap = parseGroups(groups, problems);

        if (!problems.isEmpty()) {
            throw new ConfigException(String.join("; ", problems));
        }
        return new TabConfig(headerSection, footerSection, groupMap);
    }

    public static Section parseSection(Map<String, Object> raw, String name, List<String> problems) {
        boolean enabled = true;
        List<LineTemplate> lines = List.of();

        Object enabledRaw = raw.get("enabled");
        if (enabledRaw instanceof Boolean value) {
            enabled = value;
        } else if (enabledRaw != null) {
            problems.add(name + ".enabled must be true or false");
        }

        Object linesRaw = raw.get("lines");
        if (linesRaw instanceof List<?> list) {
            List<LineTemplate> compiled = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                Object line = list.get(i);
                if (line == null) {
                    compiled.add(LineTemplate.compile(""));
                    continue;
                }
                if (!(line instanceof String text)) {
                    problems.add(name + ".lines[" + i + "] must be a string");
                    continue;
                }
                try {
                    LineTemplate template = LineTemplate.compile(text);
                    // Strict MiniMessage parse: a typo in a tag is reported now, not at runtime.
                    MiniMessages.parse(template.validationMarkup());
                    compiled.add(template);
                } catch (IllegalArgumentException e) {
                    problems.add(name + ".lines[" + i + "]: " + e.getMessage());
                } catch (RuntimeException e) {
                    problems.add(name + ".lines[" + i + "]: invalid MiniMessage: " + e.getMessage());
                }
            }
            lines = List.copyOf(compiled);
        } else if (linesRaw != null) {
            problems.add(name + ".lines must be a list");
        }
        return new Section(enabled, lines);
    }

    public static Map<String, Group> parseGroups(Map<String, Object> raw, List<String> problems) {
        Map<String, Group> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : raw.entrySet()) {
            String id = entry.getKey();
            String path = "groups." + id;
            if (!(entry.getValue() instanceof Map<?, ?> map)) {
                problems.add(path + " must be a section");
                continue;
            }
            Object priorityRaw = map.get("priority");
            if (!(priorityRaw instanceof Number number)) {
                problems.add(path + ".priority must be a number");
                continue;
            }
            String permission = map.get("permission") instanceof String p ? p : null;
            String prefix = map.get("prefix") instanceof String p ? p : "";
            String suffix = map.get("suffix") instanceof String s ? s : "";
            if (permission != null && permission.isBlank()) {
                problems.add(path + ".permission must not be blank");
            }
            if (result.values().stream().filter(Group::isDefault).count() > 0 && permission == null) {
                problems.add(path + ": only one default group (without permission) is allowed");
            }
            result.put(id, new Group(id, number.intValue(), permission, prefix, suffix));
        }
        return result;
    }

    /**
     * Validated header/footer section.
     *
     * @param enabled whether the section is rendered at all
     * @param lines   compiled lines in order
     */
    public record Section(boolean enabled, List<LineTemplate> lines) {

        public Section {
            lines = List.copyOf(lines);
        }
    }

    /**
     * Validated TAB configuration set.
     *
     * @param header header section
     * @param footer footer section
     * @param groups display groups by id
     */
    public record TabConfig(Section header, Section footer, Map<String, Group> groups) {

        public TabConfig {
            groups = Map.copyOf(groups);
        }

        public static TabConfig empty() {
            return new TabConfig(
                    new Section(false, List.of()),
                    new Section(false, List.of()),
                    Map.of());
        }
    }
}
