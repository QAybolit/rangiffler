package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * A test with a dark theme that looks at the page of its guest session.
 */
@ProbeTarget
@UiTest
class DarkSessionSample {

    @Test
    @Theme(Theme.Mode.DARK)
    void publishesThemeOfSession(@Session GuestSession guest, TestReporter reporter) {
        ThemeExtensionTest.publish(guest.page(), reporter);
    }
}
