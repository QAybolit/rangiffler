package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * A test with a light theme in a class with a dark one.
 */
@ProbeTarget
@UiTest
@Theme(Theme.Mode.DARK)
class LightMethodInDarkClassSample {

    @Test
    @Theme(Theme.Mode.LIGHT)
    void publishesTheme(Page page, TestReporter reporter) {
        ThemeExtensionTest.publish(page, reporter);
    }
}
