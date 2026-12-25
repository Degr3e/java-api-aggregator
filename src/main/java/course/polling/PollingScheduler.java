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

    public PollingScheduler(ScheduledThreadPoolExecutor pool) {
        this.pool = pool;
    }

    public synchronized void start(List<Runnable> tasks, int n, int t) {
        pool.setCorePoolSize(n);
        long delay = Math.max(1, t * 1000L);
        for (Runnable task : tasks) {
            futures.add(pool.scheduleWithFixedDelay(() -> run(task), 0, delay, TimeUnit.MILLISECONDS));
        }
    }

    public synchronized void stop() {
        for (ScheduledFuture<?> future : futures) {
            future.cancel(false);
        }
        futures.clear();
        try {
            while (pool.getActiveCount() > 0) {
                Thread.sleep(50);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void run(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            log.error("Task failed", e);
        }
    }
}
