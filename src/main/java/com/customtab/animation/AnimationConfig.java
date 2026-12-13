package com.customtab.animation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure parsing and validation of {@code animations/animations.yml}.
 *
 * <p>Every problem is collected with a path ({@code animations.moon.frames[2]}) so one reload shows
 * everything that is wrong. Frame count is derived and validated against the budget, because each
 * extra frame costs traffic on every refresh.
 */
public final class AnimationConfig {

    /** Hard cap on frames per cycle: at 2 ticks/frame this is ~2 minutes of animation. */
    public static final int MAX_FRAMES_PER_CYCLE = 240;

    private AnimationConfig() {
    }

    /**
     * @param raw whole file as a map
     * @return validated definitions by id
     * @throws IllegalArgumentException listing every problem
     */
    public static Map<String, AnimationDefinition> parse(Map<String, Object> raw) {
        List<String> problems = new ArrayList<>();
        Map<String, AnimationDefinition> result = new LinkedHashMap<>();

        for (Map.Entry<String, Object> entry : raw.entrySet()) {
            String id = entry.getKey();
            if (id.equals("enabled")) {
                continue;
            }
            String path = "animations." + id;
            if (!(entry.getValue() instanceof Map<?, ?> map)) {
                problems.add(path + " must be a section");
                continue;
            }
            try {
                result.put(id, parseOne(id, map, problems, path));
            } catch (IllegalArgumentException e) {
                problems.add(path + ": " + e.getMessage());
            }
        }

        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", problems));
        }
        return result;
    }

    private static AnimationDefinition parseOne(String id, Map<?, ?> map, List<String> problems, String path) {
        String typeName = string(map.get("type"), "FRAMES", path + ".type", problems);
        AnimationType type;
        try {
            type = AnimationType.valueOf(typeName.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            problems.add(path + ".type must be FRAMES, TYPEWRITER, GRADIENT or PULSE");
            type = AnimationType.FRAMES;
        }

        int interval = intValue(map.get("interval"), 2, path + ".interval", problems);
        int maxFrames = intValue(map.get("max-frames"), MAX_FRAMES_PER_CYCLE, path + ".max-frames", problems);
        if (maxFrames > MAX_FRAMES_PER_CYCLE) {
            problems.add(path + ".max-frames must be <= " + MAX_FRAMES_PER_CYCLE);
            maxFrames = MAX_FRAMES_PER_CYCLE;
        }

        List<String> frames = new ArrayList<>();
        String text = string(map.get("text"), "", path + ".text", problems);
        List<String> colors = new ArrayList<>();
        String colorA = "#FFFFFF";
        String colorB = "#55AAFF";

        switch (type) {
            case FRAMES -> {
                Object rawFrames = map.get("frames");
                if (rawFrames instanceof List<?> list) {
                    for (int i = 0; i < list.size(); i++) {
                        Object frame = list.get(i);
                        if (frame instanceof String frameText) {
                            frames.add(frameText);
                        } else {
                            problems.add(path + ".frames[" + i + "] must be a string");
                        }
                    }
                } else {
                    problems.add(path + ".frames must be a list");
                }
                if (frames.size() > maxFrames) {
                    problems.add(path + ".frames has " + frames.size()
                            + " entries, limit is " + maxFrames);
                }
            }
            case TYPEWRITER -> {
                if (text.isEmpty()) {
                    problems.add(path + ".text must not be empty for TYPEWRITER");
                }
                int visible = text.codePointCount(0, text.length());
                if (visible > maxFrames) {
                    problems.add(path + ".text is " + visible
                            + " characters, limit is " + maxFrames);
                }
            }
            case GRADIENT -> {
                Object rawColors = map.get("colors");
                if (rawColors instanceof List<?> list) {
                    for (Object color : list) {
                        if (color instanceof String hex) {
                            colors.add(safeHex(hex, path + ".colors", problems));
                        } else {
                            problems.add(path + ".colors entries must be #RRGGBB strings");
                        }
                    }
                } else {
                    problems.add(path + ".colors must be a list");
                }
                int visible = text.codePointCount(0, text.length());
                if (text.isEmpty()) {
                    problems.add(path + ".text must not be empty for GRADIENT");
                }
                if (visible * 2 > maxFrames) {
                    problems.add(path + ".text is " + visible + " characters; gradient needs "
                            + (visible * 2) + " frames, limit is " + maxFrames);
                }
            }
            case PULSE -> {
                colorA = safeHex(string(map.get("color-a"), colorA, path + ".color-a", problems),
                        path + ".color-a", problems);
                colorB = safeHex(string(map.get("color-b"), colorB, path + ".color-b", problems),
                        path + ".color-b", problems);
            }
        }

        // Cycle length is expressed in visible characters, not UTF-16 units, so emoji never make a
        // cycle twice as long as the admin sees in the file.
        int visible = text.codePointCount(0, text.length());
        int framesPerCycle = switch (type) {
            case FRAMES -> Math.max(1, frames.size());
            case TYPEWRITER -> Math.max(1, visible + 2); // extra hold frames
            case GRADIENT -> Math.max(2, visible * 2);
            case PULSE -> 2;
        };
        if (framesPerCycle > MAX_FRAMES_PER_CYCLE) {
            problems.add(path + ": cycle of " + framesPerCycle + " frames exceeds "
                    + MAX_FRAMES_PER_CYCLE);
            framesPerCycle = MAX_FRAMES_PER_CYCLE;
        }

        return new AnimationDefinition(id, type, frames, text, colors, colorA, colorB,
                interval, framesPerCycle);
    }

    private static String safeHex(String value, String path, List<String> problems) {
        try {
            return GradientText.normalizeHex(value);
        } catch (IllegalArgumentException e) {
            problems.add(path + ": invalid color '" + value + "' (expected #RRGGBB)");
            return "#FFFFFF";
        }
    }

    private static String string(Object value, String fallback, String path, List<String> problems) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof String text) {
            return text;
        }
        problems.add(path + " must be a string");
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
