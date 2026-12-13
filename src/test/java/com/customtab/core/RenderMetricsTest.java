package com.customtab.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RenderMetricsTest {

    @Test
    void countsSendsAndSkipsSeparately() {
        RenderMetrics metrics = new RenderMetrics();

        metrics.recordRender(1_000, true);
        metrics.recordRender(1_000, false);
        metrics.recordRender(1_000, false);

        assertEquals(3, metrics.renders());
        assertEquals(1, metrics.sent());
        assertEquals(2, metrics.skipped());
    }

    @Test
    void averagesAcrossRenders() {
        RenderMetrics metrics = new RenderMetrics();

        metrics.recordRender(1_000, true);   // 1 us
        metrics.recordRender(3_000, true);   // 3 us

        assertEquals(2.0, metrics.averageMicros(), 0.001);
    }

    @Test
    void emptyMetricsReportZeroInsteadOfNaN() {
        RenderMetrics metrics = new RenderMetrics();

        assertEquals(0.0, metrics.averageMicros(), 0.0);
        assertTrue(metrics.summary().contains("0 renders"));
    }

    @Test
    void summaryNamesParseErrorsOnlyWhenPresent() {
        RenderMetrics quiet = new RenderMetrics();
        quiet.recordRender(0, true);
        assertTrue(!quiet.summary().contains("parse errors"), quiet.summary());

        RenderMetrics broken = new RenderMetrics();
        broken.recordParseError();
        assertTrue(broken.summary().contains("1 parse errors"), broken.summary());
    }

    @Test
    void millisAreTotalNotAverage() {
        RenderMetrics metrics = new RenderMetrics();

        metrics.recordRender(2_000_000, true);
        metrics.recordRender(3_000_000, true);

        assertEquals(5, metrics.renderMillis());
    }
}
