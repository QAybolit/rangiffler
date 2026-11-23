package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Route;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that {@link HeldOperation} keeps a request until the release and lets every request go to the backend exactly once, using a fake route.
 */
@DisplayName("HeldOperation keeps a request until the release")
class HeldOperationTest {

    @Test
    @DisplayName("Keeps a request until the release")
    void shouldKeepRequestUntilRelease() {
        List<String> outcomes = new ArrayList<>();
        new GqlStubs(context()).hold("GetFeed").accept(route(() -> outcomes.add("fallback")));
        assertEquals(List.of(), outcomes, "A request of the held operation went on before the release");
    }

    @Test
    @DisplayName("Sends a request to the backend at once when the operation is released already")
    void shouldSendRequestAtOnceAfterRelease() {
        List<String> outcomes = new ArrayList<>();
        HeldOperation held = new GqlStubs(context()).hold("GetFeed");
        held.release();
        held.accept(route(() -> outcomes.add("fallback")));
        assertEquals(List.of("fallback"), outcomes, "A request that came after the release was held");
    }

    @Test
    @DisplayName("Lets every request go exactly once when the release comes while the requests arrive")
    void shouldLetEveryRequestGoOnceUnderConcurrentRelease() throws Exception {
        int total = 500;
        HeldOperation held = new GqlStubs(context()).hold("GetFeed");
        AtomicInteger fallbacks = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> tasks = new ArrayList<>();
            for (int index = 0; index < total; index++) {
                Route route = route(fallbacks::incrementAndGet);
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
        assertEquals(total, fallbacks.get(), "A request was lost or went to the backend more than once when the release came during the arrival of requests");
    }

    private static BrowserContext context() {
        return (BrowserContext) Proxy.newProxyInstance(
                BrowserContext.class.getClassLoader(),
                new Class<?>[]{BrowserContext.class},
                (proxy, method, args) -> {
                    if (!method.getName().equals("route")) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    return null;
                }
        );
    }

    private static Route route(Runnable onFallback) {
        return (Route) Proxy.newProxyInstance(
                Route.class.getClassLoader(),
                new Class<?>[]{Route.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "fallback" -> {
                        onFallback.run();
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
