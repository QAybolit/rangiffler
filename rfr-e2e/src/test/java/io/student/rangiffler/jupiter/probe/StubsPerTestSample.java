package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.TestReporter;

/**
 * Sample class of two tests that run one after another: the first registers an operation in the stubs of its own context and of a session, and the second reports whether it got the same stub objects and whether the operation still answers.
 */
@ProbeTarget
@UiTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class StubsPerTestSample {

    private static GqlStubs firstMain;
    private static GqlStubs firstSession;

    @Test
    @Order(1)
    void registers(GqlStubs stubs, @Session(useStubs = true) GuestSession guest) {
        stubs.shouldReturnBody("GetFeed", "gql/GetFeed.json");
        guest.stubs().orElseThrow().shouldReturnBody("GetFeed", "gql/GetFeed.json");
        firstMain = stubs;
        firstSession = guest.stubs().orElseThrow();
    }

    @Test
    @Order(2)
    void reports(Page page, GqlStubs stubs, @Session(useStubs = true) GuestSession guest, TestReporter reporter) {
        reporter.publishEntry("sameMain", String.valueOf(firstMain == stubs));
        reporter.publishEntry("sameSession", String.valueOf(firstSession == guest.stubs().orElseThrow()));
        page.navigate(TestConfig.frontUrl());
        reporter.publishEntry("answer", String.valueOf(page.evaluate(
                """
                async url => {
                    try {
                        const response = await fetch(url, {
                            method: 'POST',
                            headers: {'Content-Type': 'application/json', 'Authorization': 'Bearer none'},
                            body: JSON.stringify({operationName: 'GetFeed', variables: {}})
                        });
                        return response.status + ':' + await response.text();
                    } catch (error) {
                        return 'error';
                    }
                }
                """,
                TestConfig.apiUrl() + "/graphql"
        )));
    }
}
