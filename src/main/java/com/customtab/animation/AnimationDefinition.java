package com.customtab.animation;

import java.util.List;
import java.util.Objects;

/**
 * Immutable, validated definition of one animation from {@code animations/animations.yml}.
 *
 * @param id       unique name used in templates as {@code %anim:id%}
 * @param type     animation kind
 * @param frames   frame markup (FRAMES); written by the administrator in the config, so MiniMessage
 *                 tags are kept as tags; empty for the computed types
 * @param text     source text (TYPEWRITER/GRADIENT/PULSE)
 * @param colors   gradient stops as #RRGGBB (GRADIENT)
 * @param colorA   first colour of the pulse (PULSE)
 * @param colorB   second colour of the pulse (PULSE)
 * @param interval ticks between two frames (>= {@link #MIN_INTERVAL})
 * @param framesPerCycle total frames in one loop; for TYPEWRITER it is
 *                 text length + {@link #TYPEWRITER_HOLD_FRAMES}
 */
public record AnimationDefinition(
        String id,
        AnimationType type,
        List<String> frames,
        String text,
        List<String> colors,
        String colorA,
        String colorB,
        int interval,
        int framesPerCycle) {

    /** Lower bound for the interval: one refresh per tick is the server's practical maximum. */
    public static final int MIN_INTERVAL = 1;

    /** Frames a finished typewriter text stays on screen before the cycle restarts. */
    public static final int TYPEWRITER_HOLD_FRAMES = 2;

    public AnimationDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        frames = List.copyOf(frames);
        colors = List.copyOf(colors);
        if (interval < MIN_INTERVAL) {
            throw new IllegalArgumentException("animation '" + id + "': interval must be >= " + MIN_INTERVAL);
        }
        if (framesPerCycle < 1) {
            throw new IllegalArgumentException("animation '" + id + "': framesPerCycle must be >= 1");
        }
        if (type == AnimationType.FRAMES && frames.isEmpty()) {
            throw new IllegalArgumentException("animation '" + id + "': FRAMES needs at least one frame");
        }
        if (type != AnimationType.FRAMES && (text == null || text.isEmpty())) {
            throw new IllegalArgumentException("animation '" + id + "': text must not be empty");
        }
        if (type == AnimationType.GRADIENT && colors.size() < 2) {
            throw new IllegalArgumentException("animation '" + id + "': GRADIENT needs two or more colours");
        }
    }
}
