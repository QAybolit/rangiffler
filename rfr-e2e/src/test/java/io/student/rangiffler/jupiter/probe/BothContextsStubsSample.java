package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.Test;

/**
 * Sample test that registers an operation in the stubs of its own browser context and in the stubs of a session, so both have something to forget when the test ends.
 */
@ProbeTarget
@UiTest
class BothContextsStubsSample {

    @Test
    void body(GqlStubs stubs, @Session(useStubs = true) GuestSession guest) {
        stubs.shouldReturnBody("GetFeed", "gql/GetFeed.json");
        guest.stubs().orElseThrow().shouldReturnBody("GetFeed", "gql/GetFeedEmpty.json");
    }
}
