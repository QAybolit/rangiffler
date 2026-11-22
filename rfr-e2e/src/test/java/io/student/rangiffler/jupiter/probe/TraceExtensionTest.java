package io.student.rangiffler.jupiter.probe;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Runs the sample UI tests of {@link TraceSamples} through the JUnit engine against the running stand to check that {@code TraceExtension} keeps {@code trace.zip} only for a failed test.
 */
@DisplayName("TraceExtension keeps the trace of a failed test only")
@Tag("extension")
class TraceExtensionTest {

    @Test
    @DisplayName("A failed test leaves its trace")
    void shouldKeepTraceOfFailedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, true),
                List.of(run(TraceSamples.FailedSample.class).testEvents().failed().count(), written(TraceSamples.FailedSample.class, started)),
                "Sample test did not fail or its trace was not saved"
        );
    }

    @Test
    @DisplayName("A test aborted by an assumption leaves no trace")
    void shouldDiscardTraceOfAbortedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, false),
                List.of(run(TraceSamples.AbortedSample.class).testEvents().aborted().count(), written(TraceSamples.AbortedSample.class, started)),
                "Sample test was not aborted or its trace was saved"
        );
    }

    @Test
    @DisplayName("A passed test leaves no trace")
    void shouldDiscardTraceOfPassedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, false),
                List.of(run(TraceSamples.PassedSample.class).testEvents().succeeded().count(), written(TraceSamples.PassedSample.class, started)),
                "Sample test did not pass or its trace was saved"
        );
    }

    private static EngineExecutionResults run(Class<?> sample) {
        try (ExecutorService thread = Executors.newSingleThreadExecutor()) {
            return thread.submit(() -> EngineTestKit.engine("junit-jupiter")
                    .selectors(selectClass(sample))
                    .configurationParameter("rfr.testkit", "true")
                    .execute()
            ).get(2, TimeUnit.MINUTES);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while running the sample " + sample.getSimpleName(), exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Cannot run the sample " + sample.getSimpleName(), exception);
        }
    }

    private static boolean written(Class<?> sample, Instant started) {
        Path file = Path.of("test-results", sample.getSimpleName(), "body", "trace.zip");
        try {
            return Files.exists(file) && Files.getLastModifiedTime(file).toInstant().isAfter(started);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the modification time of " + file, exception);
        }
    }
}
