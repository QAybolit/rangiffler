package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.extension.PlaywrightOptions;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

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
     * Sample UI test that passes.
     */
    @ProbeTarget
    @UiTest
    static class PassedSample {

        @Test
        void body() {
        }
    }
}
