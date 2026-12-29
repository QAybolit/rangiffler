package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.extension.GqlStubsExtension;
import io.student.rangiffler.jupiter.extension.PlaywrightOptions;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.network.StubbedOperation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Runs sample tests through the JUnit engine, each in a thread of its own because Playwright keeps its instance in a thread local, to check what {@link GqlStubsExtension} gives a test.
 */
@DisplayName("GqlStubsExtension gives a test the stubs of its browser context")
@Tag("ui")
@UsePlaywright(PlaywrightOptions.class)
class GqlStubsExtensionTest {

    @Test
    @DisplayName("A registered operation is answered in the browser context of the test")
    void shouldAnswerRegisteredOperationInBrowser() {
        assertEquals(
                "{\"data\":{\"feed\":[41]}}",
                values(run(AnsweringSample.class), "answer").getFirst(),
                "The browser of the test did not get the response of the registered operation"
        );
    }

    @Test
    @DisplayName("The stubs of a test are removed while its browser context is still open")
    void shouldRemoveStubsWhileContextIsOpen() {
        String answer = values(run(LateRequestSample.class), "late").getFirst();
        assertTrue(
                answer.matches("\\d{3}:.*") && !answer.equals("200:{\"data\":{\"feed\":[41]}}"),
                "The stubs still answered after the cleanup of the test, while the context was open: " + answer
        );
    }

    @Test
    @DisplayName("A held operation gets no answer in the browser until it is released")
    void shouldHoldOperationInBrowserUntilRelease() {
        EngineExecutionResults results = run(HeldSample.class);
        assertEquals(
                List.of("pending", "answered"),
                List.of(values(results, "before").stream().findFirst().orElse("none"), values(results, "after").stream().findFirst().orElse("none")),
                "The held operation was answered before the release or did not reach the backend after it"
        );
    }

    @Test
    @DisplayName("A @BeforeEach method and the test get the same stubs")
    void shouldShareStubsBetweenBeforeEachAndTest() {
        assertEquals(
                "true",
                values(run(SharedSample.class), "same").getFirst(),
                "The @BeforeEach method and the test got different stubs"
        );
    }

    @Test
    @DisplayName("A @BeforeAll method cannot get the stubs")
    void shouldFailStubsOnBeforeAll() {
        assertEquals(
                List.of(ParameterResolutionException.class, "GqlStubs is available only in a test method or a @BeforeEach method"),
                containerFailure(run(BeforeAllSample.class)),
                "A @BeforeAll method was given the stubs or failed with another error"
        );
    }

    @Test
    @DisplayName("Two GqlStubs parameters of one test fail with a parameter resolution error")
    void shouldFailOnTwoMainStubsParameters() {
        assertEquals(
                ParameterResolutionException.class,
                failure(run(TwoMainStubsSample.class)).getClass(),
                "Two GqlStubs parameters did not fail with a parameter resolution error"
        );
    }

    @Test
    @DisplayName("The error of two GqlStubs parameters points to @Session(useStubs = true)")
    void shouldPointToSessionStubsOnTwoMainStubsParameters() {
        assertTrue(
                failure(run(TwoMainStubsSample.class)).getMessage().contains("@Session(useStubs = true)"),
                "The error of two GqlStubs parameters did not tell where the stubs of a session come from"
        );
    }

    @Test
    @DisplayName("Only a session that asks for stubs gets them")
    void shouldGiveStubsOnlyToSessionThatAsked() {
        EngineExecutionResults results = run(SessionStubsFollowSample.class);
        assertEquals(
                List.of("false", "true"),
                List.of(values(results, "plain").getFirst(), values(results, "stubbed").getFirst()),
                "A session got stubs it did not ask for or did not get the stubs it asked for"
        );
    }

    @Test
    @DisplayName("A test starts without the stubs of the previous test, in its own context and in a session")
    void shouldStartTestWithoutStubsOfPreviousTest() {
        EngineExecutionResults results = run(StubsPerTestSample.class);
        String stub = "200:{\"data\":{\"feed\":[41]}}";
        assertEquals(
                List.of(2L, 0L, 0L, List.of(stub, stub), true),
                List.of(
                        results.testEvents().succeeded().count(),
                        results.testEvents().failed().count(),
                        results.containerEvents().failed().count(),
                        List.of(values(results, "main1").getFirst(), values(results, "guest1").getFirst()),
                        List.of(values(results, "main2").getFirst(), values(results, "guest2").getFirst()).stream()
                                .allMatch(answer -> answer.matches("\\d{3}:.*") && !answer.equals(stub))
                ),
                "The sample did not run cleanly, the stubs did not answer while registered or a later test still got them"
        );
    }

    @Test
    @DisplayName("Each test gets stubs objects of its own, in its context and in a session")
    void shouldGiveEachTestStubsObjectsOfItsOwn() {
        EngineExecutionResults results = run(StubsPerTestSample.class);
        assertEquals(
                List.of(true, true),
                List.of(
                        !values(results, "mainStubs1").getFirst().equals(values(results, "mainStubs2").getFirst()),
                        !values(results, "guestStubs1").getFirst().equals(values(results, "guestStubs2").getFirst())
                ),
                "A later test got the stubs object of an earlier one, so its operations could still answer"
        );
    }

    private static EngineExecutionResults run(Class<?> sample) {
        ExecutorService thread = Executors.newSingleThreadExecutor();
        try {
            return thread.submit(() -> EngineTestKit.engine("junit-jupiter")
                    .selectors(selectClass(sample))
                    .configurationParameter("rfr.testkit", "true")
                    .execute()).get(120, TimeUnit.SECONDS);
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Cannot run the sample " + sample.getSimpleName(), e);
        } finally {
            thread.shutdownNow();
        }
    }

    private static Throwable failure(EngineExecutionResults results) {
        return results.testEvents().failed().stream()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow())
                .findFirst()
                .orElseThrow();
    }

    private static List<Object> containerFailure(EngineExecutionResults results) {
        Throwable failure = results.containerEvents().failed().stream()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow())
                .findFirst()
                .orElseThrow();
        return List.of(failure.getClass(), failure.getMessage());
    }

    private static List<String> values(EngineExecutionResults results, String key) {
        return results.allEvents().reportingEntryPublished().stream()
                .map(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs())
                .filter(pairs -> pairs.containsKey(key))
                .map(pairs -> pairs.get(key))
                .toList();
    }

    /**
     * Sample test that registers an operation and asks for it from the page, the way the frontend does.
     */
    @ProbeTarget
    @UiTest
    static class AnsweringSample {

        @Test
        void body(Page page, GqlStubs stubs, TestReporter reporter) {
            stubs.register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
            page.navigate(TestConfig.frontUrl());
            reporter.publishEntry("answer", String.valueOf(page.evaluate(
                    """
                    async url => {
                        const response = await fetch(url, {
                            method: 'POST',
                            headers: {'Content-Type': 'application/json', 'Authorization': 'Bearer none'},
                            body: JSON.stringify({operationName: 'GetFeed', variables: {}})
                        });
                        return await response.text();
                    }
                    """,
                    TestConfig.apiUrl() + "/graphql"
            )));
        }
    }

    /**
     * Sample test that registers an operation and leaves the request for it to {@link LateRequest}; {@code @UsePlaywright} and that extension stand before {@code @UiTest}, so its {@code afterEach} runs after the cleanup of the stubs and before Playwright closes the context.
     */
    @ProbeTarget
    @UsePlaywright(PlaywrightOptions.class)
    @ExtendWith(LateRequest.class)
    @UiTest
    static class LateRequestSample {

        @Test
        void body(Page page, GqlStubs stubs) {
            stubs.register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
            page.navigate(TestConfig.frontUrl());
        }
    }

    /**
     * Asks for the operation from the page of the test after it, and reports the status and the body of the answer.
     */
    static final class LateRequest implements AfterEachCallback {

        @Override
        public void afterEach(ExtensionContext context) {
            context.publishReportEntry("late", String.valueOf(BrowserContextExtension.getOrCreateBrowserContext(context).pages().getFirst().evaluate(
                    """
                    async url => {
                        const response = await fetch(url, {
                            method: 'POST',
                            headers: {'Content-Type': 'application/json', 'Authorization': 'Bearer none'},
                            body: JSON.stringify({operationName: 'GetFeed', variables: {}})
                        });
                        return response.status + ':' + await response.text();
                    }
                    """,
                    TestConfig.apiUrl() + "/graphql"
            )));
        }
    }

    /**
     * Sample test that holds an operation, starts the request from the page and releases it, the way a test looks at a loading page.
     */
    @ProbeTarget
    @UiTest
    static class HeldSample {

        @Test
        void body(Page page, GqlStubs stubs, TestReporter reporter) {
            HeldOperation held = stubs.hold("GetFeed");
            page.navigate(TestConfig.frontUrl());
            page.waitForRequest(
                    request -> request.url().equals(TestConfig.apiUrl() + "/graphql"),
                    () -> page.evaluate(
                            """
                            url => {
                                window.answer = 'pending';
                                fetch(url, {
                                    method: 'POST',
                                    headers: {'Content-Type': 'application/json', 'Authorization': 'Bearer none'},
                                    body: JSON.stringify({operationName: 'GetFeed', variables: {}})
                                }).then(response => response.text()).then(text => { window.answer = 'answered'; }).catch(error => { window.answer = 'answered'; });
                            }
                            """,
                            TestConfig.apiUrl() + "/graphql"
                    )
            );
            reporter.publishEntry("before", String.valueOf(page.evaluate("() => window.answer")));
            held.release();
            page.waitForFunction("() => window.answer !== 'pending'");
            reporter.publishEntry("after", String.valueOf(page.evaluate("() => window.answer")));
        }
    }

    /**
     * Sample test whose {@code @BeforeEach} method and test method both ask for the stubs.
     */
    @ProbeTarget
    @UiTest
    static class SharedSample {

        private GqlStubs before;

        @BeforeEach
        void prepare(GqlStubs stubs) {
            this.before = stubs;
        }

        @Test
        void body(GqlStubs stubs, TestReporter reporter) {
            reporter.publishEntry("same", String.valueOf(before == stubs));
        }
    }

    /**
     * Sample class that asks for the stubs in a class-level method.
     */
    @ProbeTarget
    @UiTest
    static class BeforeAllSample {

        @BeforeAll
        static void prepare(GqlStubs stubs) {
        }

        @Test
        void body() {
        }
    }
}
