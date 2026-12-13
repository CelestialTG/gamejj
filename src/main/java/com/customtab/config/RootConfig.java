package com.customtab.config;

import java.util.Map;
import java.util.Objects;

/**
 * Immutable snapshot of the whole configuration.
 *
 * <p>A new snapshot is built from disk and swapped in atomically only after validation
 * succeeds, so a broken file never replaces a working configuration.
 *
 * @param configVersion the {@code config-version} the file was written for
 * @param modules       per-module toggles, key = module id
 * @param update        update scheduling settings
 * @param diagnostics   diagnostics settings
 */
public record RootConfig(
        int configVersion,
        Map<String, Boolean> modules,
        Update update,
        Diagnostics diagnostics) {

    public static final int CURRENT_VERSION = 1;

    public RootConfig {
        modules = Map.copyOf(modules);
        Objects.requireNonNull(update, "update");
        Objects.requireNonNull(diagnostics, "diagnostics");
    }

    /** Defaults used on first run and as a base when keys are missing. */
    public static RootConfig defaults() {
        return new RootConfig(
                CURRENT_VERSION,
                Map.of("tab", true),
                new Update(20),
                new Diagnostics(true));
    }

    /** True when the module toggle is missing (defaults to enabled) or explicitly true. */
    public boolean isModuleEnabled(String moduleId) {
        return modules.getOrDefault(moduleId, true);
    }

    /**
     * @param intervalTicks how often components are re-rendered, in ticks
     */
    public record Update(int intervalTicks) {

        public Update {
            if (intervalTicks < 1) {
                throw new IllegalArgumentException("update.interval-ticks must be >= 1");
            }
        }
    }

    /**
     * @param logValidation log the result of every validation run
     */
    public record Diagnostics(boolean logValidation) {
    }
}
