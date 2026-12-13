package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

/**
 * Sample test with two guest sessions, one that asks for stubs and one that does not, and reports whether each of them got any.
 */
@ProbeTarget
@UiTest
class SessionStubsFollowSample {

    @Test
    void body(@Session GuestSession plain, @Session(useStubs = true) GuestSession stubbed, TestReporter reporter) {
        reporter.publishEntry("plain", String.valueOf(plain.stubs().isPresent()));
        reporter.publishEntry("stubbed", String.valueOf(stubbed.stubs().isPresent()));
    }
}
