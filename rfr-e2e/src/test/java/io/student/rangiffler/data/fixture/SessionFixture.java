package io.student.rangiffler.data.fixture;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.network.GqlStubs;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns an additional browser context of a test, its page and its stubs, and closes the context with everything in it.
 */
public final class SessionFixture implements AutoCloseable {

    private final BrowserContext context;
    private final Page page;
    private final Map<BrowserContext, GqlStubs> stubs;

    private SessionFixture(BrowserContext context, Page page) {
        this.context = context;
        this.page = page;
        this.stubs = new ConcurrentHashMap<>();
    }

    /**
     * Opens a page in the context and closes the context when the page cannot be opened.
     */
    public static SessionFixture create(BrowserContext context) {
        try {
            return new SessionFixture(context, context.newPage());
        } catch (RuntimeException | Error e) {
            try {
                context.close();
            } catch (RuntimeException | Error closeFailure) {
                e.addSuppressed(closeFailure);
            }
            throw e;
        }
    }

    public Page page() {
        return page;
    }

    /**
     * Returns the stubs of the context, which start to watch it on the first call.
     */
    public GqlStubs stubs() {
        return stubs.computeIfAbsent(context, GqlStubs::new);
    }

    /**
     * Closes the stubs while the context is still open and then the context, which closes its page; the context is closed even when the stubs cannot be.
     */
    @Override
    public void close() {
        try (context) {
            stubs.values().forEach(GqlStubs::close);
        }
    }
}
