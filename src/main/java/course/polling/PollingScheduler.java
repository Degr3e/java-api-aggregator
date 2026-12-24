package course.polling;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PollingScheduler {
    private static final Logger log = LoggerFactory.getLogger(PollingScheduler.class);

    private final ScheduledThreadPoolExecutor pool;
    private final List<ScheduledFuture<?>> futures = new ArrayList<>();
    private int generation;
    private int activeTasks;

    public PollingScheduler(ScheduledThreadPoolExecutor pool) {
        this.pool = pool;
    }

    public synchronized void start(List<Runnable> tasks, int n, int t) {
        pool.setCorePoolSize(n);
        int current = generation;
        for (Runnable task : tasks) {
            futures.add(pool.scheduleWithFixedDelay(() -> run(task, current), 0, t, TimeUnit.SECONDS));
        }
    }

    public synchronized void stop() {
        generation++;
        for (ScheduledFuture<?> future : futures) {
            future.cancel(false);
        }
        futures.clear();
        while (activeTasks > 0) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void run(Runnable task, int taskGeneration) {
        synchronized (this) {
            if (taskGeneration != generation) {
                return;
            }
            activeTasks++;
        }
        try {
            task.run();
        } catch (RuntimeException e) {
            log.error("Task failed", e);
        } finally {
            synchronized (this) {
                activeTasks--;
                notifyAll();
            }
        }
    }
}
