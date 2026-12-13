package com.customtab.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * One scheduler task for every periodic feature.
 *
 * <p>Why: with one task per feature (header, scoreboard, boss bar, ...) the server pays a task
 * context switch per feature per tick, and their intervals drift independently. The bus runs one
 * ticker and asks each registered job whether it is due, so N features cost one task and every
 * feature keeps its own interval.
 *
 * <p>Contract:
 * <ul>
 *   <li>all callbacks run on the server thread, inside the single ticker task;</li>
 *   <li>a throwing job never blocks the others; the failure is counted and reported once;</li>
 *   <li>register/unregister happen on the server thread (enable/disable), so no locking is needed;</li>
 *   <li>the bus itself is pure Java: the ticker is injected, which keeps it unit-testable.</li>
 * </ul>
 */
public final class UpdateBus {

    /**
     * A periodic job.
     *
     * @param id       stable name, used in diagnostics
     * @param interval re-run period in ticks, >= 1
     * @param job      work to perform
     */
    public record Job(String id, int interval, Consumer<Context> job) {

        public Job {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(job, "job");
            if (interval < 1) {
                throw new IllegalArgumentException("job '" + id + "' interval must be >= 1");
            }
        }
    }

    /** What a job sees when it runs. */
    public record Context(long tick, int onlinePlayers, boolean forced) {
    }

    private final Map<String, Registration> jobs = new LinkedHashMap<>();
    private final Map<String, Integer> failures = new LinkedHashMap<>();
    private final Consumer<String> errorSink;
    private long tick;

    /**
     * @param errorSink receives one line per distinct failing job, e.g. "header: NullPointerException"
     */
    public UpdateBus(Consumer<String> errorSink) {
        this.errorSink = Objects.requireNonNull(errorSink, "errorSink");
    }

    /** Registers or replaces a job by id. */
    public void register(Job job) {
        Objects.requireNonNull(job, "job");
        jobs.put(job.id(), new Registration(job, tick));
    }

    public void unregister(String id) {
        jobs.remove(id);
    }

    public boolean has(String id) {
        return jobs.containsKey(id);
    }

    /** Changes the period of a registered job without resetting its phase. */
    public void setInterval(String id, int interval) {
        Registration registration = jobs.get(id);
        if (registration == null) {
            return;
        }
        jobs.put(id, new Registration(
                new Job(id, Math.max(1, interval), registration.job().job()), registration.lastRun));
    }

    public int size() {
        return jobs.size();
    }

    /**
     * Runs every job that is due. Called once per server tick by the owner.
     *
     * @return ids of the jobs that ran, for tests and diagnostics
     */
    public java.util.List<String> tick(int onlinePlayers) {
        tick++;
        java.util.List<String> ran = new java.util.ArrayList<>();
        for (Map.Entry<String, Registration> entry : jobs.entrySet()) {
            Registration registration = entry.getValue();
            if (tick - registration.lastRun < registration.job().interval()) {
                continue;
            }
            registration.lastRun = tick;
            run(registration.job(), onlinePlayers, false);
            ran.add(entry.getKey());
        }
        return ran;
    }

    /** Runs one job immediately, keeping its phase (used by reload and by tests). */
    public boolean runNow(String id, int onlinePlayers) {
        Registration registration = jobs.get(id);
        if (registration == null) {
            return false;
        }
        registration.lastRun = tick;
        run(registration.job(), onlinePlayers, true);
        return true;
    }

    private void run(Job job, int onlinePlayers, boolean forced) {
        try {
            job.job().accept(new Context(tick, onlinePlayers, forced));
        } catch (RuntimeException e) {
            // One bad job must never stop the ticker. The first failure is reported with its
            // message; later ones are only counted, so a broken template cannot flood the console
            // once per tick. The count is visible through failures(String).
            int count = failures.merge(job.id(), 1, Integer::sum);
            if (count == 1) {
                errorSink.accept(job.id() + ": " + e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
    }

    /** How many times a job has failed since it was registered. */
    public int failures(String id) {
        return failures.getOrDefault(id, 0);
    }

    public long currentTick() {
        return tick;
    }

    /** Per-job state; {@code lastRun} is mutable, the job itself is not. */
    private static final class Registration {

        private final Job job;
        private long lastRun;

        Registration(Job job, long lastRun) {
            this.job = job;
            this.lastRun = lastRun;
        }

        Job job() {
            return job;
        }
    }
}
