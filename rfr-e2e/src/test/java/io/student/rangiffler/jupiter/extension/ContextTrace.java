package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Tracing;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The Playwright trace of one browser context of a test: it is recorded for every test and kept, with an Allure attachment, only when the test failed.
 */
final class ContextTrace {

    private final BrowserContext context;
    private final String file;

    private ContextTrace(BrowserContext context, String file) {
        this.context = context;
        this.file = file;
    }

    /**
     * Starts the trace of the context and returns it only when it has started, so a trace that is kept can always be stopped.
     */
    static ContextTrace started(BrowserContext context, String file, String title) {
        context.tracing().start(new Tracing.StartOptions()
                .setScreenshots(true)
                .setSnapshots(true)
                .setSources(true)
                .setTitle(title));
        return new ContextTrace(context, file);
    }

    /**
     * Stops the trace and discards it when the test passed or was aborted by an assumption; otherwise saves it as {@code file} and attaches it to the Allure report.
     * The folder is named after the full class name, the method and a short hash of the test's unique id, so repeated, parameterized and overloaded runs and classes with the same simple name never overwrite each other.
     * A trace that cannot be saved fails the test with the path in the message, and the failure of the test itself stays the first one; if the folder cannot be created, the trace is not stopped and is lost, because Playwright closes the context next.
     */
    void finish(ExtensionContext extensionContext) {
        if (extensionContext.getExecutionException().filter(exception -> !(exception instanceof TestAbortedException)).isEmpty()) {
            context.tracing().stop();
            return;
        }
        Path path = Path.of(
                "test-results",
                extensionContext.getRequiredTestClass().getName(),
                "%s-%08x".formatted(extensionContext.getRequiredTestMethod().getName(), extensionContext.getUniqueId().hashCode()),
                file
        );
        try {
            Files.createDirectories(path.getParent());
            context.tracing().stop(new Tracing.StopOptions().setPath(path));
            try (InputStream content = Files.newInputStream(path)) {
                Allure.attachment(file, "application/zip", content, AttachmentOptions.withFileExtension(".zip"));
            }
        } catch (IOException | PlaywrightException exception) {
            throw new IllegalStateException("Cannot save the trace of the failed test to " + path, exception);
        }
    }
}
