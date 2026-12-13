package com.customtab.animation;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongFunction;

/**
 * Caches one rendered string per (animation, frame) pair.
 *
 * <p>Most animations are identical for every player, so computing them once and reusing the value
 * across players removes almost all per-tick cost. The cache is bounded by the number of defined
 * animations times their cycle length, both of which are validated at load time.
 *
 * <p>Threading: concurrent map; entries are immutable strings. Reloads build a new renderer with a
 * new cache instead of clearing the old one, so a reload never mutates a cache another thread may be
 * reading.
 */
public final class AnimationCache {

    private record Key(String animation, int frame) {
    }

    private final ConcurrentHashMap<Key, String> cache = new ConcurrentHashMap<>();

    /**
     * @param animationId animation name
     * @param frame       frame index
     * @param compute     produces the frame text when missing
     */
    public String frame(String animationId, int frame, LongFunction<String> compute) {
        Objects.requireNonNull(animationId, "animationId");
        Objects.requireNonNull(compute, "compute");
        return cache.computeIfAbsent(new Key(animationId, frame), key -> compute.apply(key.frame()));
    }

    public int size() {
        return cache.size();
    }
}
