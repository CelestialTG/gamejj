package com.customtab.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure validation and parsing of the root configuration. No Bukkit, no file IO:
 * takes raw YAML data and returns either a validated {@link RootConfig} or a list of problems.
 */
public final class ConfigValidator {

    private ConfigValidator() {
    }

    /**
     * @param raw parsed YAML structure (may be empty but never null)
     * @return immutable config snapshot
     * @throws ConfigException with every problem joined when validation fails
     */
    public static RootConfig parse(Map<String, Object> raw) {
        List<String> problems = new ArrayList<>();
        RootConfig defaults = RootConfig.defaults();

        int version = intValue(raw.get("config-version"), defaults.configVersion(), "config-version", problems);
        if (version > RootConfig.CURRENT_VERSION) {
            problems.add("config-version " + version + " is newer than this build supports ("
                    + RootConfig.CURRENT_VERSION + "); update CUSTOMTAB");
        }

        Map<String, Boolean> modules = new LinkedHashMap<>(defaults.modules());
        Object modulesRaw = raw.get("modules");
        if (modulesRaw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() == null) {
                    problems.add("modules: entry with empty id");
                    continue;
                }
                String key = entry.getKey().toString();
                if (!(entry.getValue() instanceof Boolean value)) {
                    problems.add("modules." + key + " must be true or false");
                    continue;
                }
                modules.put(key, value);
            }
        } else if (modulesRaw != null) {
            problems.add("modules must be a section");
        }

        int intervalTicks = defaults.update().intervalTicks();
        boolean logValidation = defaults.diagnostics().logValidation();
        Object updateRaw = raw.get("update");
        if (updateRaw instanceof Map<?, ?> update) {
            intervalTicks = intValue(update.get("interval-ticks"), intervalTicks, "update.interval-ticks", problems);
            if (intervalTicks < 1) {
                problems.add("update.interval-ticks must be >= 1");
                intervalTicks = defaults.update().intervalTicks();
            }
        } else if (updateRaw != null) {
            problems.add("update must be a section");
        }
        Object diagnosticsRaw = raw.get("diagnostics");
        if (diagnosticsRaw instanceof Map<?, ?> diagnostics) {
            Object log = diagnostics.get("log-validation");
            if (log instanceof Boolean value) {
                logValidation = value;
            } else if (log != null) {
                problems.add("diagnostics.log-validation must be true or false");
            }
        } else if (diagnosticsRaw != null) {
            problems.add("diagnostics must be a section");
        }

        if (!problems.isEmpty()) {
            throw new ConfigException(String.join("; ", problems));
        }
        return new RootConfig(version, modules, new RootConfig.Update(intervalTicks),
                new RootConfig.Diagnostics(logValidation));
    }

    private static int intValue(Object value, int fallback, String path, List<String> problems) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        problems.add(path + " must be a number");
        return fallback;
    }
}
