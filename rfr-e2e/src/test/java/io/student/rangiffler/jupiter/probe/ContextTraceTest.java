package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.extension.PlaywrightOptions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Runs sample UI tests through the JUnit engine, each in a thread of its own because Playwright keeps its instance in a thread local and closes it with the engine run, to check that the trace of a browser context, of the test or of a session, is kept only for a failed test and never overwrites the trace of another run.
 */
@DisplayName("The trace of a browser context is kept for a failed test only")
@Tag("ui")
@UsePlaywright(PlaywrightOptions.class)
class ContextTraceTest {

    private static final String MAIN = "trace.zip";
    private static final String SESSION = "trace-session-0.zip";

    @Test
    @DisplayName("A failed test leaves the trace of its context")
    void shouldKeepTraceOfFailedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1, 1),
                List.of(failures(run(FailedSample.class)), TraceFiles.written(FailedSample.class, MAIN, started).size()),
                "Sample test did not fail or its trace was not saved"
        );
    }

    @Test
    @DisplayName("The folder of a trace is named after the method and eight hex digits of the test id")
    void shouldNameTraceFolderAfterMethodAndHash() {
        Instant started = Instant.now();
        run(FailedSample.class);

        assertEquals(
                List.of(true),
                TraceFiles.written(FailedSample.class, MAIN, started).stream()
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
                List.of(2, 2),
                List.of(failures(run(RepeatedSample.class)), TraceFiles.written(RepeatedSample.class, MAIN, started).size()),
                "Repetitions did not both fail or one trace overwrote the other"
        );
    }

    @Test
    @DisplayName("Two arguments of a failed parameterized test leave two traces")
    void shouldKeepTraceOfEveryArgument() {
        Instant started = Instant.now();

        assertEquals(
                List.of(2, 2),
                List.of(failures(run(ParameterizedSample.class)), TraceFiles.written(ParameterizedSample.class, MAIN, started).size()),
                "Arguments did not both fail or one trace overwrote the other"
        );
    }

    @Test
    @DisplayName("Two overloaded failed methods leave two traces")
    void shouldKeepTraceOfEveryOverload() {
        Instant started = Instant.now();

        assertEquals(
                List.of(2, 2),
                List.of(failures(run(OverloadedSample.class)), TraceFiles.written(OverloadedSample.class, MAIN, started).size()),
                "Overloads did not both fail or one trace overwrote the other"
        );
    }

    @Test
    @DisplayName("A test whose body passes but whose @AfterEach fails leaves its trace")
    void shouldKeepTraceWhenAfterEachFails() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1, 1),
                List.of(failures(run(FailedAfterEachSample.class)), TraceFiles.written(FailedAfterEachSample.class, MAIN, started).size()),
                "Sample test did not fail in @AfterEach or its trace was not saved"
        );
    }

    @Test
    @DisplayName("A test aborted by an assumption leaves no trace")
    void shouldDiscardTraceOfAbortedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1, 0),
                List.of(aborted(run(AbortedSample.class)), TraceFiles.written(AbortedSample.class, MAIN, started).size()),
                "Sample test was not aborted or its trace was saved"
        );
    }

    @Test
    @DisplayName("A test aborted in @BeforeEach leaves no trace")
    void shouldDiscardTraceOfTestAbortedInBeforeEach() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1, 0),
                List.of(aborted(run(AbortedBeforeEachSample.class)), TraceFiles.written(AbortedBeforeEachSample.class, MAIN, started).size()),
                "Sample test was not aborted in @BeforeEach or its trace was saved"
        );
    }

    @Test
    @DisplayName("A passed test leaves no trace")
    void shouldDiscardTraceOfPassedTest() {
        Instant started = Instant.now();

        assertEquals(
                List.of(1, 0),
                List.of(Math.toIntExact(run(PassedSample.class).testEvents().succeeded().count()), TraceFiles.written(PassedSample.class, MAIN, started).size()),
                "Sample test did not pass or its trace was saved"
        );
    }

    @Test
    @DisplayName("A failed test leaves the trace of its session context next to the trace of its own context")
    void shouldKeepTraceOfSessionContextOfFailedTest() {
        Instant started = Instant.now();
        run(FailedSessionSample.class);

        assertEquals(
                List.of(1, 1),
                List.of(TraceFiles.written(FailedSessionSample.class, MAIN, started).size(), TraceFiles.written(FailedSessionSample.class, SESSION, started).size()),
                "Failed test did not leave both its own trace and the trace of its session context"
        );
    }

    @Test
    @DisplayName("A test aborted by an assumption leaves no trace of its session context")
    void shouldDiscardTraceOfSessionContextOfAbortedTest() {
        Instant started = Instant.now();
        run(AbortedSessionSample.class);

        assertEquals(
                0,
                TraceFiles.written(AbortedSessionSample.class, SESSION, started).size(),
                "Aborted test left the trace of its session context"
        );
    }

    @Test
    @DisplayName("The failure of a test stays the first one when its trace cannot be saved")
    void shouldKeepOwnFailureFirstWhenFolderIsBlocked() {
        block(UnwritableSample.class);

        assertEquals(
                "Sample failure",
                failure(run(UnwritableSample.class)).getMessage(),
                "Failure of the sample test was not the first one"
        );
    }

    @Test
    @DisplayName("A trace whose folder cannot be created is reported with its path")
    void shouldReportPathWhenFolderIsBlocked() {
        block(UnwritableSample.class);

        assertTrue(
                reported(UnwritableSample.class, failure(run(UnwritableSample.class))),
                "Unsaved trace was not reported with its path"
        );
    }

    @Test
    @DisplayName("A trace that Playwright cannot stop is reported with its path")
    void shouldReportPathWhenPlaywrightCannotStopTrace() {
        assertTrue(
                reported(ClosedContextSample.class, failure(run(ClosedContextSample.class))),
                "Trace that Playwright could not stop was not reported with its path"
        );
    }

    private static int failures(EngineExecutionResults results) {
        return Math.toIntExact(results.testEvents().failed().count());
    }

    private static int aborted(EngineExecutionResults results) {
        return Math.toIntExact(results.testEvents().aborted().count());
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
        String expected = Pattern.quote("Cannot save the trace of the failed test to " + TraceFiles.folder(sample) + File.separator)
                + "body-[0-9a-f]{8}" + Pattern.quote(File.separator + MAIN);
        return Arrays.stream(failure.getSuppressed())
                .map(suppressed -> Objects.toString(suppressed.getMessage()))
                .anyMatch(message -> message.matches(expected));
    }

    private static void block(Class<?> sample) {
        Path blocker = TraceFiles.folder(sample);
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

    /**
     * Sample UI test that fails.
     */
    @ProbeTarget
    @UiTest
    static class FailedSample {

        @Test
        void body() {
            Assertions.fail("Sample failure");
        }
    }

    /**
     * Sample UI test that fails in each of its two repetitions.
     */
    @ProbeTarget
    @UiTest
    static class RepeatedSample {

        @RepeatedTest(2)
        void body() {
            Assertions.fail("Sample failure");
        }
    }

    /**
     * Sample UI test that fails for each of its two arguments.
     */
    @ProbeTarget
    @UiTest
    static class ParameterizedSample {

        @ParameterizedTest
        @ValueSource(strings = {"first", "second"})
        void body(String value) {
            Assertions.fail("Sample failure for " + value);
        }
    }

    /**
     * Sample UI test with two overloaded methods that both fail.
     */
    @ProbeTarget
    @UiTest
    static class OverloadedSample {

        @Test
        void body() {
            Assertions.fail("Sample failure");
        }

        @Test
        void body(TestInfo info) {
            Assertions.fail("Sample failure of " + info.getDisplayName());
        }
    }

    /**
     * Sample UI test whose body passes and whose {@code @AfterEach} method fails.
     */
    @ProbeTarget
    @UiTest
    static class FailedAfterEachSample {

        @Test
        void body() {
        }

        @AfterEach
        void check() {
            Assertions.fail("Sample failure after the body");
        }
    }

    /**
     * Sample UI test that an assumption aborts.
     */
    @ProbeTarget
    @UiTest
    static class AbortedSample {

        @Test
        void body() {
            Assumptions.abort("Sample abort");
        }
    }

    /**
     * Sample UI test that an assumption aborts in {@code @BeforeEach}, before the body.
     */
    @ProbeTarget
    @UiTest
    static class AbortedBeforeEachSample {

        @BeforeEach
        void prepare() {
            Assumptions.abort("Sample abort before the body");
        }

        @Test
        void body() {
        }
    }

    /**
     * Sample UI test that passes.
     */
    @ProbeTarget
    @UiTest
    static class PassedSample {

        @Test
        void body() {
        }
    }

    /**
     * Sample UI test with a guest session that fails.
     */
    @ProbeTarget
    @UiTest
    static class FailedSessionSample {

        @Test
        void body(@Session GuestSession guest) {
            Assertions.fail("Sample failure");
        }
    }

    /**
     * Sample UI test with a guest session that an assumption aborts.
     */
    @ProbeTarget
    @UiTest
    static class AbortedSessionSample {

        @Test
        void body(@Session GuestSession guest) {
            Assumptions.abort("Sample abort");
        }
    }

    /**
     * Sample UI test that closes its own browser context and then fails, so Playwright cannot stop the trace.
     */
    @ProbeTarget
    @UiTest
    static class ClosedContextSample {

        @Test
        void body(BrowserContext context) {
            context.close();
            Assertions.fail("Sample failure");
        }
    }

    /**
     * Sample UI test that fails, for a probe that blocks the folder of its trace.
     */
    @ProbeTarget
    @UiTest
    static class UnwritableSample {

        @Test
        void body() {
            Assertions.fail("Sample failure");
        }
    }
}
