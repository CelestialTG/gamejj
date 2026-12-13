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
        long placeholderCacheMillis = defaults.update().placeholderCacheMillis();
        boolean logValidation = defaults.diagnostics().logValidation();
        Object updateRaw = raw.get("update");
        if (updateRaw instanceof Map<?, ?> update) {
            intervalTicks = intValue(update.get("interval-ticks"), intervalTicks, "update.interval-ticks", problems);
            if (intervalTicks < 1) {
                problems.add("update.interval-ticks must be >= 1");
                intervalTicks = defaults.update().intervalTicks();
            }
            Object cache = update.get("placeholder-cache-millis");
            if (cache instanceof Number number) {
                placeholderCacheMillis = number.longValue();
                if (placeholderCacheMillis < 0) {
                    problems.add("update.placeholder-cache-millis must be >= 0");
                    placeholderCacheMillis = defaults.update().placeholderCacheMillis();
                }
            } else if (cache != null) {
                problems.add("update.placeholder-cache-millis must be a number");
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

        RootConfig.ResourcePack resourcePack = parseResourcePack(raw.get("resource-pack"), problems);

        if (!problems.isEmpty()) {
            throw new ConfigException(String.join("; ", problems));
        }
        return new RootConfig(version, modules, new RootConfig.Update(intervalTicks, placeholderCacheMillis),
                new RootConfig.Diagnostics(logValidation), resourcePack);
    }

    private static RootConfig.ResourcePack parseResourcePack(Object raw, List<String> problems) {
        RootConfig.ResourcePack defaults = RootConfig.ResourcePack.defaults();
        if (raw == null) {
            return defaults;
        }
        if (!(raw instanceof Map<?, ?> map)) {
            problems.add("resource-pack must be a section");
            return defaults;
        }

        boolean enabled = boolValue(map.get("enabled"), defaults.enabled(), "resource-pack.enabled", problems);
        String hosting = stringValue(map.get("hosting"), defaults.hosting(), "resource-pack.hosting", problems);
        if (!hosting.equals("builtin") && !hosting.equals("external")) {
            problems.add("resource-pack.hosting must be 'builtin' or 'external'");
        }

        Map<?, ?> builtinRaw = map.get("builtin") instanceof Map<?, ?> b ? b : Map.of();
        int port = intValue(builtinRaw.get("port"), defaults.builtin().port(), "resource-pack.builtin.port", problems);
        if (port < 1 || port > 65535) {
            problems.add("resource-pack.builtin.port must be 1..65535");
            port = defaults.builtin().port();
        }
        String publicUrl = stringValue(builtinRaw.get("public-url"), defaults.builtin().publicUrl(),
                "resource-pack.builtin.public-url", problems);

        Map<?, ?> externalRaw = map.get("external") instanceof Map<?, ?> e ? e : Map.of();
        String url = stringValue(externalRaw.get("url"), defaults.external().url(), "resource-pack.external.url", problems);
        String sha1 = stringValue(externalRaw.get("sha1"), defaults.external().sha1(), "resource-pack.external.sha1", problems);
        if (!sha1.equals("auto") && !sha1.matches("(?:[0-9a-fA-F]{40})")) {
            problems.add("resource-pack.external.sha1 must be 'auto' or a 40 character hex hash");
        }

        Map<?, ?> deliveryRaw = map.get("delivery") instanceof Map<?, ?> d ? d : Map.of();
        boolean prompt = boolValue(deliveryRaw.get("prompt"), defaults.delivery().prompt(),
                "resource-pack.delivery.prompt", problems);
        boolean required = boolValue(deliveryRaw.get("required"), defaults.delivery().required(),
                "resource-pack.delivery.required", problems);
        boolean sendOnJoin = boolValue(deliveryRaw.get("send-on-join"), defaults.delivery().sendOnJoin(),
                "resource-pack.delivery.send-on-join", problems);

        Map<?, ?> assetsRaw = map.get("assets") instanceof Map<?, ?> a ? a : Map.of();
        long maxSourceBytes = longValue(assetsRaw.get("max-source-bytes"), defaults.assets().maxSourceBytes(),
                "resource-pack.assets.max-source-bytes", problems);
        int maxSourceSize = intValue(assetsRaw.get("max-source-size"), defaults.assets().maxSourceSize(),
                "resource-pack.assets.max-source-size", problems);
        int maxGlyphHeight = intValue(assetsRaw.get("max-glyph-height"), defaults.assets().maxGlyphHeight(),
                "resource-pack.assets.max-glyph-height", problems);
        int maxGlyphWidth = intValue(assetsRaw.get("max-glyph-width"), defaults.assets().maxGlyphWidth(),
                "resource-pack.assets.max-glyph-width", problems);
        int maxGlyphsPerImage = intValue(assetsRaw.get("max-glyphs-per-image"), defaults.assets().maxGlyphsPerImage(),
                "resource-pack.assets.max-glyphs-per-image", problems);
        int maxGlyphsTotal = intValue(assetsRaw.get("max-glyphs-total"), defaults.assets().maxGlyphsTotal(),
                "resource-pack.assets.max-glyphs-total", problems);
        int targetScale = intValue(assetsRaw.get("target-scale"), defaults.assets().targetScale(),
                "resource-pack.assets.target-scale", problems);
        int maxFrames = intValue(assetsRaw.get("max-frames"), defaults.assets().maxFrames(),
                "resource-pack.assets.max-frames", problems);

        try {
            return new RootConfig.ResourcePack(enabled, hosting,
                    new RootConfig.ResourcePack.Builtin(port, publicUrl),
                    new RootConfig.ResourcePack.External(url, sha1),
                    new RootConfig.ResourcePack.Delivery(prompt, required, sendOnJoin),
                    new RootConfig.ResourcePack.Assets(maxSourceBytes, maxSourceSize, maxGlyphHeight,
                            maxGlyphWidth, maxGlyphsPerImage, maxGlyphsTotal, targetScale,
                            maxFrames));
        } catch (IllegalArgumentException e) {
            problems.add("resource-pack: " + e.getMessage());
            return defaults;
        }
    }

    private static String stringValue(Object value, String fallback, String path, List<String> problems) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof String text) {
            return text;
        }
        problems.add(path + " must be a string");
        return fallback;
    }

    private static boolean boolValue(Object value, boolean fallback, String path, List<String> problems) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean flag) {
            return flag;
        }
        problems.add(path + " must be true or false");
        return fallback;
    }

    private static long longValue(Object value, long fallback, String path, List<String> problems) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        problems.add(path + " must be a number");
        return fallback;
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
