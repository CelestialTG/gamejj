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
        return cache.frame(id, frame, ignored -> build(definition, frame));
    }

    private static String build(AnimationDefinition definition, int frame) {
        return switch (definition.type()) {
            case FRAMES -> GradientText.literal(definition.frames().get(frame % definition.frames().size()));
            case TYPEWRITER -> {
                String text = definition.text();
                int revealed = AnimationTimeline.revealedChars(text, definition.framesPerCycle(), frame);
                yield GradientText.literal(text.substring(0, Math.min(revealed, text.length())));
            }
            case GRADIENT -> {
                int offset = AnimationTimeline.gradientOffset(definition.framesPerCycle(), frame,
                        definition.text().length());
                yield GradientText.gradient(GradientText.literal(definition.text()),
                        definition.colors(), offset);
            }
            case PULSE -> GradientText.solid(GradientText.literal(definition.text()),
                    AnimationTimeline.pulseOn(frame) ? definition.colorA() : definition.colorB());
        };
    }

    public AnimationCache cache() {
        return cache;
    }
}
