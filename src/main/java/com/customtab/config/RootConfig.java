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
 * @param resourcePack  resource pack hosting and delivery settings
 */
public record RootConfig(
        int configVersion,
        Map<String, Boolean> modules,
        Update update,
        Diagnostics diagnostics,
        ResourcePack resourcePack) {

    public static final int CURRENT_VERSION = 2;

    public RootConfig {
        modules = Map.copyOf(modules);
        Objects.requireNonNull(update, "update");
        Objects.requireNonNull(diagnostics, "diagnostics");
        Objects.requireNonNull(resourcePack, "resourcePack");
    }

    /** Defaults used on first run and as a base when keys are missing. */
    public static RootConfig defaults() {
        return new RootConfig(
                CURRENT_VERSION,
                Map.of("tab", true, "pack", true, "animation", true, "presets", true),
                new Update(20, 0),
                new Diagnostics(true),
                ResourcePack.defaults());
    }

    /** True when the module toggle is missing (defaults to enabled) or explicitly true. */
    public boolean isModuleEnabled(String moduleId) {
        return modules.getOrDefault(moduleId, true);
    }

    /**
     * @param intervalTicks how often components are re-rendered, in ticks
     */
    public record Update(int intervalTicks, long placeholderCacheMillis) {

        public Update {
            if (intervalTicks < 1) {
                throw new IllegalArgumentException("update.interval-ticks must be >= 1");
            }
            if (placeholderCacheMillis < 0) {
                throw new IllegalArgumentException("update.placeholder-cache-millis must be >= 0");
            }
        }
    }

    /**
     * @param logValidation log the result of every validation run
     */
    public record Diagnostics(boolean logValidation) {
    }

    /**
     * @param enabled   master switch for resource pack generation and delivery
     * @param hosting   {@code builtin} or {@code external}
     * @param builtin   settings of the built-in HTTP host
     * @param external  settings of an externally hosted pack
     * @param delivery  how the pack is offered to players
     * @param assets    import budgets
     */
    public record ResourcePack(boolean enabled, String hosting, Builtin builtin, External external,
                               Delivery delivery, Assets assets) {

        public ResourcePack {
            Objects.requireNonNull(hosting, "hosting");
            if (!hosting.equals("builtin") && !hosting.equals("external")) {
                throw new IllegalArgumentException("resource-pack.hosting must be builtin or external");
            }
            Objects.requireNonNull(builtin, "builtin");
            Objects.requireNonNull(external, "external");
            Objects.requireNonNull(delivery, "delivery");
            Objects.requireNonNull(assets, "assets");
        }

        public static ResourcePack defaults() {
            return new ResourcePack(false, "builtin",
                    new Builtin(8765, ""),
                    new External("", "auto"),
                    new Delivery(true, false, true),
                    Assets.defaults());
        }

        /**
         * @param port      HTTP port of the built-in host
         * @param publicUrl URL players reach; must be set before the pack can be delivered
         */
        public record Builtin(int port, String publicUrl) {

            public Builtin {
                Objects.requireNonNull(publicUrl, "publicUrl");
                if (port < 1 || port > 65535) {
                    throw new IllegalArgumentException("resource-pack.builtin.port must be 1..65535");
                }
            }
        }

        /**
         * @param url  public URL of the externally hosted ZIP
         * @param sha1 {@code auto} to compute it, or a literal hash
         */
        public record External(String url, String sha1) {

            public External {
                Objects.requireNonNull(url, "url");
                Objects.requireNonNull(sha1, "sha1");
            }
        }

        /**
         * @param prompt       show the confirmation prompt
         * @param required     force acceptance (client may kick on decline)
         * @param sendOnJoin   deliver automatically on join
         */
        public record Delivery(boolean prompt, boolean required, boolean sendOnJoin) {
        }

        /**
         * @param maxSourceBytes    largest accepted source image
         * @param maxSourceSize     largest accepted source side
         * @param maxGlyphHeight    tallest glyph
         * @param maxGlyphWidth     widest glyph (display width of one cell)
         * @param maxGlyphsPerImage glyphs per image
         * @param maxGlyphsTotal    glyphs per pack
         * @param targetScale       source pixels to output pixels
         * @param maxFrames         animation frames taken from one GIF
         */
        public record Assets(long maxSourceBytes, int maxSourceSize, int maxGlyphHeight,
                             int maxGlyphWidth, int maxGlyphsPerImage, int maxGlyphsTotal,
                             int targetScale, int maxFrames) {

            public static Assets defaults() {
                return new Assets(8L * 1024 * 1024, 2048, 64, 64, 4000, 6000, 2, 16);
            }

            /** Converts to the engine budget, validating ranges in one place. */
            public com.customtab.image.AssetBudget toBudget() {
                return new com.customtab.image.AssetBudget(maxSourceBytes, maxSourceSize,
                        maxGlyphHeight, maxGlyphWidth, maxGlyphsPerImage, maxGlyphsTotal, 2048,
                        targetScale, maxFrames);
            }
        }
    }
}
