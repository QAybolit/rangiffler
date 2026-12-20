package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.jupiter.extension.ScreenshotDiffExtension;
import io.student.rangiffler.visual.ScreenshotDiff;
import io.student.rangiffler.visual.ScreenshotMismatchError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;

/**
 * Runs sample tests that throw screenshot mismatches through the JUnit engine and looks for the image diffs {@link ScreenshotDiffExtension} left in the Allure results.
 * The names of the images carry a mark of this run, because the results of earlier runs stay in the directory.
 */
@DisplayName("ScreenshotDiffExtension attaches an image diff for every screenshot mismatch")
@Tag("extension")
class ScreenshotDiffExtensionTest {

    private static final String RUN = UUID.randomUUID().toString();

    @Test
    @DisplayName("A mismatch of the test gets an image diff")
    void shouldAttachDiffOfThrownMismatch() {
        run("thrown");
        assertEquals(1, attached(diff("thrown")), "The mismatch of the test did not get exactly one image diff");
    }

    @Test
    @DisplayName("Every mismatch inside nested assertAll gets an image diff")
    void shouldAttachDiffsOfNestedAssertAll() {
        run("nested");
        assertEquals(
                List.of(1, 1),
                List.of(attached(diff("first")), attached(diff("second"))),
                "A mismatch inside assertAll did not get exactly one image diff"
        );
    }

    @Test
    @DisplayName("A mismatch found twice by assertAll gets one image diff")
    void shouldAttachOneDiffForMismatchFoundTwice() {
        run("once");
        assertEquals(1, attached(diff("once")), "A mismatch that assertAll keeps twice did not get exactly one image diff");
    }

    @Test
    @DisplayName("A mismatch that is the cause of the failure gets an image diff")
    void shouldAttachDiffOfCause() {
        run("cause");
        assertEquals(1, attached(diff("cause")), "The mismatch that caused the failure did not get exactly one image diff");
    }

    @Test
    @DisplayName("A mismatch that is a suppressed failure gets an image diff")
    void shouldAttachDiffOfSuppressedFailure() {
        run("suppressed");
        assertEquals(1, attached(diff("suppressed")), "The suppressed mismatch did not get exactly one image diff");
    }

    @Test
    @DisplayName("A mismatch of sizes gets an image diff without the difference picture")
    void shouldAttachDiffWithoutDifferencePicture() {
        run("sizes");
        assertEquals(
                1,
                attached("{\"expected\":\"" + uri(id("sizes") + "-e") + "\",\"actual\":\"" + uri(id("sizes") + "-a") + "\"}"),
                "The mismatch of sizes did not get exactly one image diff"
        );
    }

    @Test
    @DisplayName("A failure without a mismatch gets no image diff")
    void shouldAttachNothingWithoutMismatch() {
        int before = attachedDiffs();
        run("plain");
        assertEquals(before, attachedDiffs(), "A failure without a screenshot mismatch got an image diff");
    }

    @Test
    @DisplayName("The test keeps failing with its own error")
    void shouldKeepErrorOfTest() {
        assertEquals(
                "The screenshot '" + id("kept") + "' differs",
                run("kept").testEvents().failed().stream()
                        .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow().getMessage())
                        .findFirst()
                        .orElse("passed"),
                "The extension changed the failure of the test"
        );
    }

    private static EngineExecutionResults run(String method) {
        return EngineTestKit.engine("junit-jupiter")
                .selectors(selectMethod(Sample.class, method))
                .configurationParameter("rfr.testkit", "true")
                .execute();
    }

    private static String id(String name) {
        return name + "-" + RUN;
    }

    private static ScreenshotMismatchError mismatch(String name) {
        return new ScreenshotMismatchError(
                "The screenshot '" + id(name) + "' differs",
                new ScreenshotDiff(id(name), bytes(id(name) + "-e"), bytes(id(name) + "-a"), bytes(id(name) + "-d"))
        );
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String uri(String text) {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes(text));
    }

    private static String diff(String name) {
        return "{\"expected\":\"" + uri(id(name) + "-e") + "\",\"actual\":\"" + uri(id(name) + "-a") + "\",\"diff\":\"" + uri(id(name) + "-d") + "\"}";
    }

    private static int attached(String content) {
        try (Stream<Path> files = Files.list(TestConfig.allureResults())) {
            return (int) files.filter(file -> file.toString().endsWith(".imagediff")).filter(file -> read(file).equals(content)).count();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the Allure results", e);
        }
    }

    private static int attachedDiffs() {
        try (Stream<Path> files = Files.list(TestConfig.allureResults())) {
            return (int) files.filter(file -> file.toString().endsWith(".imagediff")).count();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the Allure results", e);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the image diff " + file, e);
        }
    }

    /**
     * Sample tests that fail with screenshot mismatches, and one that fails without.
     */
    @ProbeTarget
    @ExtendWith(ScreenshotDiffExtension.class)
    static class Sample {

        @Test
        void thrown() {
            throw mismatch("thrown");
        }

        @Test
        void kept() {
            throw mismatch("kept");
        }

        @Test
        void nested() {
            assertAll(
                    "outer",
                    () -> {
                        throw mismatch("first");
                    },
                    () -> assertAll("inner", () -> {
                        throw mismatch("second");
                    })
            );
        }

        @Test
        void once() {
            assertAll("outer", () -> {
                throw mismatch("once");
            });
        }

        @Test
        void cause() {
            throw new IllegalStateException("The check failed", mismatch("cause"));
        }

        @Test
        void suppressed() {
            IllegalStateException failure = new IllegalStateException("The check failed");
            failure.addSuppressed(mismatch("suppressed"));
            throw failure;
        }

        @Test
        void sizes() {
            throw new ScreenshotMismatchError(
                    "The screenshot '" + id("sizes") + "' differs",
                    new ScreenshotDiff(id("sizes"), bytes(id("sizes") + "-e"), bytes(id("sizes") + "-a"), new byte[0])
            );
        }

        @Test
        void plain() {
            throw new IllegalStateException("The check failed without a screenshot");
        }
    }
}
