package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.jupiter.annotation.Theme;
import org.junit.jupiter.api.Test;

/**
 * A test with a theme in a class that does not let Playwright create a browser context.
 */
@ProbeTarget
@Theme(Theme.Mode.DARK)
class ThemeWithoutPlaywrightSample {

    @Test
    void runs() {
    }
}
