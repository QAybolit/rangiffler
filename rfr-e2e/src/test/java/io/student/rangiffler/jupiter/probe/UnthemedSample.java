package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * A test without a theme.
 */
@ProbeTarget
@UiTest
class UnthemedSample {

    @Test
    void publishesTheme(Page page, TestReporter reporter) {
        ThemeExtensionTest.publish(page, reporter);
    }
}
