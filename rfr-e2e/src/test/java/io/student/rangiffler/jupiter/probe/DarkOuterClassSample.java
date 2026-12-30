package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * A test in a nested class of a class with a dark theme.
 */
@ProbeTarget
@UiTest
@Theme(Theme.Mode.DARK)
class DarkOuterClassSample {

    @Nested
    class Inner {

        @Test
        void publishesTheme(Page page, TestReporter reporter) {
            ThemeExtensionTest.publish(page, reporter);
        }
    }
}
