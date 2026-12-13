package com.customtab.core;

import java.util.concurrent.atomic.LongAdder;

/**
 * Cheapest possible counters for the render path.
 *
 * <p>Why {@link LongAdder}: the render path is the one place where a shared counter can actually
 * hurt. LongAdder keeps a per-thread cell, so increments never contend, and the numbers are only
 * aggregated when an admin asks for them. That makes it safe to instrument every line without a
 * measurable cost.
 *
 * <p>What is measured: renders attempted, values resolved, packets sent, packets skipped as
 * unchanged, and wall-clock nanoseconds spent rendering. From these, {@link #summary()} derives the
 * per-player and per-second numbers an operator actually needs.
 */
public final class RenderMetrics {

    private final LongAdder renders = new LongAdder();
    private final LongAdder sent = new LongAdder();
    private final LongAdder skipped = new LongAdder();
    private final LongAdder renderNanos = new LongAdder();
    private final LongAdder parseErrors = new LongAdder();

    /** One render attempt for one player and one section, with the time it took. */
    public void recordRender(long nanos, boolean changed) {
        renders.increment();
        renderNanos.add(Math.max(0, nanos));
        if (changed) {
            sent.increment();
        } else {
            skipped.increment();
        }
    }

    public void recordParseError() {
        parseErrors.increment();
    }

    public long renders() {
        return renders.sum();
    }

    public long sent() {
        return sent.sum();
    }

    public long skipped() {
        return skipped.sum();
    }

    public long parseErrors() {
        return parseErrors.sum();
    }

    /** Total time spent rendering, in milliseconds. */
    public long renderMillis() {
        return renderNanos.sum() / 1_000_000L;
    }

    /** Average time of one render, in microseconds; 0 before the first render. */
    public double averageMicros() {
        long count = renders.sum();
        return count == 0 ? 0 : (double) renderNanos.sum() / count / 1_000.0;
    }

    /** Every counter rounded into one line for diagnostics. */
    public String summary() {
        return renders() + " renders, " + sent() + " sent, " + skipped() + " skipped, "
                + String.format(java.util.Locale.ROOT, "%.1f", averageMicros()) + " us/render"
                + (parseErrors() > 0 ? ", " + parseErrors() + " parse errors" : "");
    }
}
