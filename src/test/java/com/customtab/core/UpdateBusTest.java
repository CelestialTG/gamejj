package com.customtab.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class UpdateBusTest {

    private final List<String> errors = new ArrayList<>();

    /** Simulates the plugin ticker: one bus tick per server tick. */
    private static void runTicks(UpdateBus bus, int ticks, int online) {
        for (int i = 0; i < ticks; i++) {
            bus.tick(online);
        }
    }

    @Test
    void jobRunsOnItsOwnInterval() {
        UpdateBus bus = new UpdateBus(errors::add);
        List<Long> runs = new ArrayList<>();
        bus.register(new UpdateBus.Job("a", 2, context -> runs.add(context.tick())));

        runTicks(bus, 6, 0);

        // Interval 2 over 6 ticks: ticks 2, 4, 6.
        assertEquals(List.of(2L, 4L, 6L), runs);
    }

    @Test
    void jobsKeepIndependentIntervals() {
        UpdateBus bus = new UpdateBus(errors::add);
        int[] fast = {0};
        int[] slow = {0};
        bus.register(new UpdateBus.Job("fast", 1, context -> fast[0]++));
        bus.register(new UpdateBus.Job("slow", 5, context -> slow[0]++));

        runTicks(bus, 5, 0);

        assertEquals(5, fast[0]);
        assertEquals(1, slow[0]);
    }

    @Test
    void oneBusTickDrivesEveryRegisteredJob() {
        UpdateBus bus = new UpdateBus(errors::add);
        bus.register(new UpdateBus.Job("a", 1, context -> { }));
        bus.register(new UpdateBus.Job("b", 1, context -> { }));

        // The point of the bus: N features are driven by one call per server tick.
        assertEquals(List.of("a", "b"), bus.tick(0));
        assertEquals(2, bus.size());
    }

    @Test
    void failingJobDoesNotStopTheOthers() {
        UpdateBus bus = new UpdateBus(errors::add);
        int[] healthy = {0};
        bus.register(new UpdateBus.Job("bad", 1, context -> {
            throw new IllegalStateException("boom");
        }));
        bus.register(new UpdateBus.Job("good", 1, context -> healthy[0]++));

        runTicks(bus, 3, 0);

        assertEquals(3, healthy[0], "the healthy job keeps running");
        assertEquals(3, bus.failures("bad"));
        assertEquals(1, errors.size(), "only the first failure is reported, not one per tick");
        assertTrue(errors.get(0).startsWith("bad: IllegalStateException"), errors.get(0));
    }

    @Test
    void changingIntervalKeepsThePhase() {
        UpdateBus bus = new UpdateBus(errors::add);
        int[] runs = {0};
        bus.register(new UpdateBus.Job("a", 10, context -> runs[0]++));

        runTicks(bus, 10, 0);          // first run at tick 10
        assertEquals(1, runs[0]);
        bus.setInterval("a", 2);       // shorten: next run after 2 more ticks, not immediately
        runTicks(bus, 1, 0);
        assertEquals(1, runs[0], "the phase is kept, not reset");
        runTicks(bus, 1, 0);
        assertEquals(2, runs[0]);
    }

    @Test
    void unregisteredJobStopsRunning() {
        UpdateBus bus = new UpdateBus(errors::add);
        int[] runs = {0};
        bus.register(new UpdateBus.Job("a", 1, context -> runs[0]++));
        runTicks(bus, 2, 0);

        bus.unregister("a");
        runTicks(bus, 3, 0);

        assertEquals(2, runs[0]);
        assertFalse(bus.has("a"));
    }

    @Test
    void runNowIgnoresTheInterval() {
        UpdateBus bus = new UpdateBus(errors::add);
        int[] runs = {0};
        bus.register(new UpdateBus.Job("a", 100, context -> runs[0]++));

        assertTrue(bus.runNow("a", 0));
        assertEquals(1, runs[0]);
        assertFalse(bus.runNow("missing", 0));
    }

    @Test
    void contextCarriesTheTickAndThePlayerCount() {
        UpdateBus bus = new UpdateBus(errors::add);
        UpdateBus.Context[] seen = new UpdateBus.Context[1];
        bus.register(new UpdateBus.Job("a", 1, context -> seen[0] = context));

        bus.tick(7);

        assertEquals(7, seen[0].onlinePlayers());
        assertFalse(seen[0].forced());
    }

    @Test
    void invalidIntervalIsRejectedAtRegistration() {
        UpdateBus bus = new UpdateBus(errors::add);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> bus.register(new UpdateBus.Job("a", 0, context -> { })));
    }
}
