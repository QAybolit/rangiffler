package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.Test;

/**
 * Sample test that asks for the stubs of its own browser context twice, which the extension must refuse.
 */
@ProbeTarget
@UiTest
class TwoMainStubsSample {

    @Test
    void body(GqlStubs first, GqlStubs second) {
    }
}
