package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * A test with a dark theme that looks at a page it opens itself after its own page.
 */
@ProbeTarget
@UiTest
class DarkNewPageSample {

    @Test
    @Theme(Theme.Mode.DARK)
    void publishesThemeOfNewPage(Page page, TestReporter reporter) {
        ThemeExtensionTest.publish(page.context().newPage(), reporter);
    }
}
