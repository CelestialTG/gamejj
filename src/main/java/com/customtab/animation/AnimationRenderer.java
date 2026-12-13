package com.customtab.animation;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Produces the visible string of an animation for one server tick.
 *
 * <p>Output is MiniMessage markup, ready to be parsed by the normal pipeline. Rendering is pure:
 * definition + tick in, string out, so frames are cached and shared between players.
 */
public final class AnimationRenderer {

    private final Map<String, AnimationDefinition> definitions;
    private final AnimationCache cache;

    public AnimationRenderer(Map<String, AnimationDefinition> definitions, AnimationCache cache) {
        this.definitions = Map.copyOf(Objects.requireNonNull(definitions, "definitions"));
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    public static AnimationRenderer empty() {
        return new AnimationRenderer(Map.of(), new AnimationCache());
    }

    /** True when {@code %anim:id%} can be resolved. */
    public boolean has(String id) {
        return definitions.containsKey(id);
    }

    /** Animation ids, recomputed on each call: for commands and diagnostics only, not hot. */
    public List<String> ids() {
        return List.copyOf(definitions.keySet());
    }

    /**
     * @param id         animation name
     * @param serverTick current tick
     * @return markup for the visible frame, or {@code null} when the animation is unknown
     */
    public String frame(String id, long serverTick) {
        AnimationDefinition definition = definitions.get(id);
        if (definition == null) {
            return null;
        }
        int frame = AnimationTimeline.frame(definition, serverTick);
        // The builder is only invoked on a cache miss: one render per (animation, frame) for the whole
        // server, however many players and however many lines reference it.
        return cache.frame(id, frame, ignored -> build(definition, frame));
    }

    /**
     * Frame texts are written by the administrator in {@code animations.yml} and may contain
     * MiniMessage tags ({@code <gray>◐</gray>}); they are passed through untouched, exactly like the
     * literal parts of a header line. The computed types colour plain text and escape it themselves.
     */
    private static String build(AnimationDefinition definition, int frame) {
        return switch (definition.type()) {
            case FRAMES -> definition.frames().get(frame % definition.frames().size());
            case TYPEWRITER -> GradientText.literal(AnimationTimeline.reveal(definition.text(),
                    definition.framesPerCycle(), frame));
            case GRADIENT -> GradientText.cyclic(definition.text(), definition.colors(),
                    AnimationTimeline.gradientOffset(definition.framesPerCycle(), frame,
                            codePoints(definition.text())));
            case PULSE -> GradientText.solid(GradientText.literal(definition.text()),
                    AnimationTimeline.pulseOn(frame) ? definition.colorA() : definition.colorB());
        };
    }

    /** Visible length of a text: code points, so emoji count as one character. */
    private static int codePoints(String text) {
        return text.codePointCount(0, text.length());
    }

    public AnimationCache cache() {
        return cache;
    }
}
