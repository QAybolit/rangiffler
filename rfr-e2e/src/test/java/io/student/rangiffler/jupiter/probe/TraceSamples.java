package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.extension.PlaywrightOptions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Holds the sample UI tests of {@link TraceExtensionTest} and carries the Playwright options for them, because Playwright reads {@code @UsePlaywright} from the outermost class of a test.
 */
@UsePlaywright(PlaywrightOptions.class)
final class TraceSamples {

    private TraceSamples() {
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
