package course;

import course.polling.PollingScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

class PollingSchedulerTest {
    private final ScheduledThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(1);
    private final PollingScheduler scheduler = new PollingScheduler(pool);
    private final CountDownLatch release = new CountDownLatch(1);

    @AfterEach
    void tearDown() {
        release.countDown();
        scheduler.stop();
        pool.shutdownNow();
    }

    @Test
    void runsNotMoreThanNTasksAtOnce() throws Exception {
        CountDownLatch started = new CountDownLatch(2);
        AtomicInteger calls = new AtomicInteger();
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            tasks.add(() -> {
                calls.incrementAndGet();
                started.countDown();
                waitFor(release);
            });
        }

        scheduler.start(tasks, 2, 60);

        assertTrue(started.await(5, TimeUnit.SECONDS));
        assertEquals(2, calls.get());
    }

    @Test
    void repeatsTaskEvenAfterError() {
        AtomicInteger calls = new AtomicInteger();
        scheduler.start(List.of(() -> {
            calls.incrementAndGet();
            throw new IllegalStateException("test");
        }), 1, 1);

        await().atMost(5, TimeUnit.SECONDS).until(() -> calls.get() >= 2);
    }

    @Test
    void repeatsWithoutPauseWhenIntervalIsZero() {
        AtomicInteger calls = new AtomicInteger();
        scheduler.start(List.of(calls::incrementAndGet), 1, 0);

        await().atMost(5, TimeUnit.SECONDS).until(() -> calls.get() >= 3);
    }

    @Test
    void stopWaitsForRunningTask() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        scheduler.start(List.of(() -> {
            started.countDown();
            waitFor(release);
        }), 1, 60);
        assertTrue(started.await(5, TimeUnit.SECONDS));

        CompletableFuture<Void> stopping = CompletableFuture.runAsync(scheduler::stop);
        assertThrows(Exception.class, () -> stopping.get(200, TimeUnit.MILLISECONDS));

        release.countDown();
        stopping.get(5, TimeUnit.SECONDS);
    }

    private static void waitFor(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
