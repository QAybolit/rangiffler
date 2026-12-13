package io.student.rangiffler.network.test;

import com.microsoft.playwright.Route;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.network.test.PlaywrightFakes.Outcome;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static io.student.rangiffler.network.test.PlaywrightFakes.context;
import static io.student.rangiffler.network.test.PlaywrightFakes.route;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that {@link HeldOperation} keeps a request until the release and lets every request go to the backend exactly once, using a fake route.
 */
@DisplayName("HeldOperation keeps a request until the release")
class HeldOperationTest {

    @Test
    @DisplayName("Keeps a request until the release")
    void shouldKeepRequestUntilRelease() {
        List<Outcome> outcomes = new ArrayList<>();
        new GqlStubs(context()).hold("GetFeed").accept(route(outcomes));
        assertEquals(List.of(), outcomes, "A request of the held operation went on before the release");
    }

    @Test
    @DisplayName("Sends a request to the backend at once when the operation is released already")
    void shouldSendRequestAtOnceAfterRelease() {
        List<Outcome> outcomes = new ArrayList<>();
        HeldOperation held = new GqlStubs(context()).hold("GetFeed");
        held.release();
        held.accept(route(outcomes));
        assertEquals(List.of(Outcome.fallback()), outcomes, "A request that came after the release was held");
    }

    @Test
    @DisplayName("Lets every request go exactly once when the release comes while the requests arrive")
    void shouldLetEveryRequestGoOnceUnderConcurrentRelease() throws Exception {
        int total = 500;
        HeldOperation held = new GqlStubs(context()).hold("GetFeed");
        List<Outcome> outcomes = new CopyOnWriteArrayList<>();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> tasks = new ArrayList<>();
            for (int index = 0; index < total; index++) {
                Route route = route(outcomes);
                tasks.add(pool.submit(() -> {
                    start.await();
                    held.accept(route);
                    return null;
                }));
            }
            tasks.add(pool.submit(() -> {
                start.await();
                held.release();
                return null;
            }));
            start.countDown();
            for (Future<?> task : tasks) {
                task.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(total, outcomes.size(), "A request was lost or went to the backend more than once when the release came during the arrival of requests");
    }
}
