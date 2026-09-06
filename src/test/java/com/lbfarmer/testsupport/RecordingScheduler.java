package com.lbfarmer.testsupport;

import com.lbfarmer.scheduler.SchedulerAdapter;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/** {@link SchedulerAdapter} that records scheduled tasks without executing them. */
public final class RecordingScheduler implements SchedulerAdapter {
    /** A recorded scheduling call. */
    public record Call(String kind, Runnable task, long delayTicks, long periodTicks) {
    }

    public final List<Call> calls = new ArrayList<>();
    public final List<FakeTask> tasks = new ArrayList<>();

    private Task record(String kind, Runnable task, long delay, long period) {
        FakeTask fake = new FakeTask();
        synchronized (calls) {
            calls.add(new Call(kind, task, delay, period));
            tasks.add(fake);
        }
        return fake;
    }

    @Override
    public Task run(Runnable task) {
        return record("run", task, 0, 0);
    }

    @Override
    public Task runLater(Runnable task, long delayTicks) {
        return record("runLater", task, delayTicks, 0);
    }

    @Override
    public Task runAsync(Runnable task) {
        return record("runAsync", task, 0, 0);
    }

    @Override
    public Task runAsyncRepeating(Runnable task, long delayTicks, long periodTicks) {
        return record("runAsyncRepeating", task, delayTicks, periodTicks);
    }

    @Override
    public Task runAt(Location location, Runnable task) {
        return record("runAt", task, 0, 0);
    }

    @Override
    public Task runFor(Entity entity, Runnable task) {
        return record("runFor", task, 0, 0);
    }

    @Override
    public void close() {
        synchronized (calls) {
            for (FakeTask task : tasks) {
                task.cancel();
            }
        }
    }

    /** Task handle whose state can be inspected in tests. */
    public static final class FakeTask implements Task {
        private volatile boolean cancelled;

        @Override
        public void cancel() {
            cancelled = true;
        }

        @Override
        public boolean cancelled() {
            return cancelled;
        }
    }
}
