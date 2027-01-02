package io.student.rangiffler.data.fixture;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.network.GqlStubs;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Owns an additional browser context, its page and its stubs.
 */
public final class BrowserSessionFixture implements SessionFixture<Page> {

    private final Supplier<BrowserContext> contexts;
    private final Map<BrowserContext, GqlStubs> stubs = new ConcurrentHashMap<>();
    private Optional<BrowserContext> context = Optional.empty();
    private Optional<Page> page = Optional.empty();

    /**
     * Uses the supplied factory to open the browser context when requested.
     */
    public BrowserSessionFixture(Supplier<BrowserContext> contexts) {
        this.contexts = contexts;
    }

    @Override
    public Page session() {
        return page.orElseThrow();
    }

    /**
     * Opens a page and closes the context if opening the page fails.
     */
    @Override
    public void create() {
        if (context.isPresent()) {
            throw new IllegalStateException("The session already owns a browser context");
        }
        BrowserContext opened = contexts.get();
        context = Optional.of(opened);
        try {
            page = Optional.of(opened.newPage());
        } catch (RuntimeException | Error failure) {
            try {
                close();
            } catch (RuntimeException | Error closeFailure) {
                failure.addSuppressed(closeFailure);
            }
            throw failure;
        }
    }

    /**
     * Returns the stubs of the context, which start to watch it on the first call.
     */
    public GqlStubs stubs() {
        return stubs.computeIfAbsent(context.orElseThrow(), GqlStubs::new);
    }

    /**
     * Closes the stubs while the context is open and then closes the context.
     */
    @Override
    public void close() {
        context.ifPresent(opened -> {
            context = Optional.empty();
            page = Optional.empty();
            try (opened) {
                stubs.values().forEach(GqlStubs::close);
            } finally {
                stubs.clear();
            }
        });
    }
}
