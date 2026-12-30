package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * A test with a dark theme of its own.
 */
@ProbeTarget
@UiTest
class DarkMethodSample {

    @Test
    @Theme(Theme.Mode.DARK)
    void publishesTheme(Page page, TestReporter reporter) {
        ThemeExtensionTest.publish(page, reporter);
    }
}
