package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Runs the sample UI tests of {@link TraceSamples} through the JUnit engine, which needs Chromium and, unless {@code rfr.standCheck} is false, the running stand, to check that {@code TraceExtension} keeps {@code trace.zip} only for a failed test and never overwrites the trace of another run.
 */
@DisplayName("TraceExtension keeps the trace of a failed test only")
@Tag("extension")
class TraceExtensionTest {

    @Test
    @DisplayName("A failed test leaves its trace")
    void shouldKeepTraceOfFailedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, 1),
                List.of(run(TraceSamples.FailedSample.class).testEvents().failed().count(), written(TraceSamples.FailedSample.class, started).size()),
                "Sample test did not fail or its trace was not saved"
        );
    }

    @Test
    @DisplayName("The folder of a trace is named after the method and eight hex digits of the test id")
    void shouldNameTraceFolderAfterMethodAndHash() {
        Instant started = Instant.now();
        run(TraceSamples.FailedSample.class);

        assertEquals(
                List.of(true),
                written(TraceSamples.FailedSample.class, started).stream()
                        .map(trace -> trace.getParent().getFileName().toString().matches("body-[0-9a-f]{8}"))
                        .toList(),
                "Trace folder was not named after the method and the hash of the test id"
        );
    }

    @Test
    @DisplayName("Two repetitions of a failed test leave two traces")
    void shouldKeepTraceOfEveryRepetition() {
        Instant started = Instant.now();

        assertEquals(
                List.of(2L, 2),
                List.of(run(TraceSamples.RepeatedSample.class).testEvents().failed().count(), written(TraceSamples.RepeatedSample.class, started).size()),
                "Repetitions did not both fail or one trace overwrote the other"
        );
    }

    @Test
    @DisplayName("Two arguments of a failed parameterized test leave two traces")
    void shouldKeepTraceOfEveryArgument() {
        Instant started = Instant.now();

        assertEquals(
                List.of(2L, 2),
                List.of(run(TraceSamples.ParameterizedSample.class).testEvents().failed().count(), written(TraceSamples.ParameterizedSample.class, started).size()),
                "Arguments did not both fail or one trace overwrote the other"
        );
    }

    @Test
    @DisplayName("Two overloaded failed methods leave two traces")
    void shouldKeepTraceOfEveryOverload() {
        Instant started = Instant.now();

        assertEquals(
                List.of(2L, 2),
                List.of(run(TraceSamples.OverloadedSample.class).testEvents().failed().count(), written(TraceSamples.OverloadedSample.class, started).size()),
                "Overloads did not both fail or one trace overwrote the other"
        );
    }

    @Test
    @DisplayName("A test whose body passes but whose @AfterEach fails leaves its trace")
    void shouldKeepTraceWhenAfterEachFails() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, 1),
                List.of(run(TraceSamples.FailedAfterEachSample.class).testEvents().failed().count(), written(TraceSamples.FailedAfterEachSample.class, started).size()),
                "Sample test did not fail in @AfterEach or its trace was not saved"
        );
    }

    @Test
    @DisplayName("A test aborted by an assumption leaves no trace")
    void shouldDiscardTraceOfAbortedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, 0),
                List.of(run(TraceSamples.AbortedSample.class).testEvents().aborted().count(), written(TraceSamples.AbortedSample.class, started).size()),
                "Sample test was not aborted or its trace was saved"
        );
    }

    @Test
    @DisplayName("A test aborted in @BeforeEach leaves no trace")
    void shouldDiscardTraceOfTestAbortedInBeforeEach() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, 0),
                List.of(run(TraceSamples.AbortedBeforeEachSample.class).testEvents().aborted().count(), written(TraceSamples.AbortedBeforeEachSample.class, started).size()),
                "Sample test was not aborted in @BeforeEach or its trace was saved"
        );
    }

    @Test
    @DisplayName("A passed test leaves no trace")
    void shouldDiscardTraceOfPassedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1L, 0),
                List.of(run(TraceSamples.PassedSample.class).testEvents().succeeded().count(), written(TraceSamples.PassedSample.class, started).size()),
                "Sample test did not pass or its trace was saved"
        );
    }

    @Test
    @DisplayName("The failure of a test stays the first one when its trace cannot be saved")
    void shouldKeepOwnFailureFirstWhenFolderIsBlocked() {
        block(TraceSamples.UnwritableSample.class);

        assertEquals(
                "Sample failure",
                failure(run(TraceSamples.UnwritableSample.class)).getMessage(),
                "Failure of the sample test was not the first one"
        );
    }

    @Test
    @DisplayName("A trace whose folder cannot be created is reported with its path")
    void shouldReportPathWhenFolderIsBlocked() {
        block(TraceSamples.UnwritableSample.class);

        assertTrue(
                reported(TraceSamples.UnwritableSample.class, failure(run(TraceSamples.UnwritableSample.class))),
                "Unsaved trace was not reported with its path"
        );
    }

    @Test
    @DisplayName("A trace that Playwright cannot stop is reported with its path")
    void shouldReportPathWhenPlaywrightCannotStopTrace() {
        assertTrue(
                reported(TraceSamples.ClosedContextSample.class, failure(run(TraceSamples.ClosedContextSample.class))),
                "Trace that Playwright could not stop was not reported with its path"
        );
    }

    private static EngineExecutionResults run(Class<?> sample) {
        ExecutorService thread = Executors.newSingleThreadExecutor(task -> {
            Thread daemon = new Thread(task, "trace-probe-" + sample.getSimpleName());
            daemon.setDaemon(true);
            return daemon;
        });
        EngineExecutionResults results;
        try {
            results = execute(thread, sample);
        } catch (RuntimeException | Error failure) {
            try {
                stop(thread, sample);
            } catch (RuntimeException stopping) {
                failure.addSuppressed(stopping);
            }
            throw failure;
        }
        stop(thread, sample);
        return results;
    }

    private static EngineExecutionResults execute(ExecutorService thread, Class<?> sample) {
        try {
            EngineExecutionResults results = thread.submit(() -> EngineTestKit.engine("junit-jupiter")
                    .selectors(selectClass(sample))
                    .configurationParameter("rfr.testkit", "true")
                    .execute()
            ).get(TestConfig.standTimeout().plus(Duration.ofMinutes(2)).toMillis(), TimeUnit.MILLISECONDS);
            results.containerEvents().failed().stream().findFirst().ifPresent(event -> {
                Optional<Throwable> cause = event.getRequiredPayload(TestExecutionResult.class).getThrowable();
                throw new IllegalStateException(
                        "Container of the sample " + sample.getSimpleName() + " failed: " + cause.map(Objects::toString).orElse("no cause given"),
                        cause.orElse(null)
                );
            });
            return results;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while running the sample " + sample.getSimpleName(), exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Cannot run the sample " + sample.getSimpleName(), exception);
        }
    }

    private static void stop(ExecutorService thread, Class<?> sample) {
        thread.shutdownNow();
        try {
            if (!thread.awaitTermination(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("The thread of the sample " + sample.getSimpleName() + " did not stop in 30 s");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while stopping the thread of the sample " + sample.getSimpleName(), exception);
        }
    }

    private static Throwable failure(EngineExecutionResults results) {
        return results.testEvents().failed().stream()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow())
                .findFirst()
                .orElseThrow();
    }

    private static boolean reported(Class<?> sample, Throwable failure) {
        String expected = Pattern.quote("Cannot save the trace of the failed test to " + folder(sample) + File.separator)
                + "body-[0-9a-f]{8}" + Pattern.quote(File.separator + "trace.zip");
        return Arrays.stream(failure.getSuppressed())
                .map(suppressed -> Objects.toString(suppressed.getMessage()))
                .anyMatch(message -> message.matches(expected));
    }

    private static void block(Class<?> sample) {
        Path blocker = folder(sample);
        try {
            Files.createDirectories(blocker.getParent());
            if (Files.isDirectory(blocker)) {
                throw new IllegalStateException("Move the folder " + blocker + " away: the probe needs a file in its place");
            }
            if (Files.notExists(blocker)) {
                Files.createFile(blocker);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot put a file where the trace folder would be at " + blocker, exception);
        }
    }

    private static Path folder(Class<?> sample) {
        return Path.of("test-results", sample.getName());
    }

    private static List<Path> written(Class<?> sample, Instant started) {
        Path folder = folder(sample);
        if (Files.notExists(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(folder)) {
            return files
                    .filter(file -> file.getFileName().toString().equals("trace.zip"))
                    .filter(file -> modified(file).isAfter(started))
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot list the traces in " + folder, exception);
        }
    }

    private static Instant modified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the modification time of " + file, exception);
        }
    }
}
