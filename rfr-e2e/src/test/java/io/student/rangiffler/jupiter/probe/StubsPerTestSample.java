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
 * Sample class of two tests that run one after another: the first stubs an operation in its own context and in a session and reports what both answer and which stubs objects it got, and the second stubs nothing and reports the same.
 */
@ProbeTarget
@UiTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class StubsPerTestSample {

    @Test
    @Order(1)
    void stubs(Page page, GqlStubs stubs, @Session(useStubs = true) GuestSession guest, TestReporter reporter) {
        stubs.shouldReturnBody("GetFeed", "gql/GetFeed.json");
        guest.stubs().orElseThrow().shouldReturnBody("GetFeed", "gql/GetFeed.json");
        reporter.publishEntry("mainStubs1", String.valueOf(System.identityHashCode(stubs)));
        reporter.publishEntry("guestStubs1", String.valueOf(System.identityHashCode(guest.stubs().orElseThrow())));
        reporter.publishEntry("main1", answer(page));
        reporter.publishEntry("guest1", answer(guest.page()));
    }

    @Test
    @Order(2)
    void asks(Page page, GqlStubs stubs, @Session(useStubs = true) GuestSession guest, TestReporter reporter) {
        reporter.publishEntry("mainStubs2", String.valueOf(System.identityHashCode(stubs)));
        reporter.publishEntry("guestStubs2", String.valueOf(System.identityHashCode(guest.stubs().orElseThrow())));
        reporter.publishEntry("main2", answer(page));
        reporter.publishEntry("guest2", answer(guest.page()));
    }

    private static String answer(Page page) {
        page.navigate(TestConfig.frontUrl());
        return String.valueOf(page.evaluate(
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
        ));
    }
}
