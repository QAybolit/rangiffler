package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Records the Playwright trace of every UI test and keeps {@code trace.zip}, attached to the Allure report, only for the tests that failed, in a folder named after the full class name and the method plus a short hash of the test's unique id, so repeated, parameterized and overloaded runs never overwrite each other; the browser context is the one that {@code BrowserContextExtension} of Playwright creates for the test.
 */
public final class TraceExtension implements BeforeEachCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(TraceExtension.class);

    /**
     * Starts the trace before the {@code @BeforeEach} methods run, so their steps are recorded too.
     */
    @Override
    public void beforeEach(ExtensionContext extensionContext) {
        BrowserContext context = BrowserContextExtension.getOrCreateBrowserContext(extensionContext);
        context.tracing().start(new Tracing.StartOptions()
                .setScreenshots(true)
                .setSnapshots(true)
                .setSources(true)
                .setTitle(extensionContext.getDisplayName()));
        extensionContext.getStore(NAMESPACE).put(BrowserContext.class, context);
    }

    /**
     * Runs after the test and its {@code @AfterEach} methods but before Playwright closes the context, so the trace can still be stopped.
     * A test that passed or was aborted by an assumption discards the trace, and a test whose trace did not start, because an earlier extension failed first, has nothing to stop.
     * A trace that cannot be saved fails the test with the path in the message, and the failure of the test itself stays the first one.
     * If the folder of the trace cannot be created, the trace is not stopped and is lost, the failure with the path is reported, and Playwright closes the context next.
     */
    @Override
    public void afterEach(ExtensionContext extensionContext) {
        BrowserContext context = extensionContext.getStore(NAMESPACE).get(BrowserContext.class, BrowserContext.class);
        if (context == null) {
            return;
        }
        if (extensionContext.getExecutionException().filter(exception -> !(exception instanceof TestAbortedException)).isEmpty()) {
            context.tracing().stop();
            return;
        }
        Path file = Path.of(
                "test-results",
                extensionContext.getRequiredTestClass().getName(),
                "%s-%08x".formatted(extensionContext.getRequiredTestMethod().getName(), extensionContext.getUniqueId().hashCode()),
                "trace.zip"
        );
        try {
            Files.createDirectories(file.getParent());
            context.tracing().stop(new Tracing.StopOptions().setPath(file));
            try (InputStream content = Files.newInputStream(file)) {
                Allure.attachment("trace.zip", "application/zip", content, AttachmentOptions.withFileExtension(".zip"));
            }
        } catch (IOException | PlaywrightException exception) {
            throw new IllegalStateException("Cannot save the trace of the failed test to " + file, exception);
        }
    }
}
