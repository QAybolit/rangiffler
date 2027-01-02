package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.impl.junit.BrowserExtension;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.UserSession;
import io.student.rangiffler.data.db.ApiUserRepository;
import io.student.rangiffler.data.db.AuthUserRepository;
import io.student.rangiffler.data.fixture.AllureSessionFixture;
import io.student.rangiffler.data.fixture.UserFixture;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.PlaywrightOptions;
import io.student.rangiffler.jupiter.extension.SessionExtension;
import io.student.rangiffler.jupiter.extension.UserExtension;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.StubbedOperation;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.opentest4j.AssertionFailedError;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

/**
 * Runs sample tests through the JUnit engine, each in a thread of its own because Playwright keeps its instance in a thread local and closes it with the engine run, to check when {@link SessionExtension} opens, signs in and closes the additional browser contexts.
 */
@DisplayName("SessionExtension opens, signs in and closes additional browser contexts")
@Tag("ui")
@UsePlaywright(PlaywrightOptions.class)
class SessionExtensionTest {

    private static final String GONE = "auth=false,api=false";

    @Test
    @DisplayName("A guest session is a separate context with nobody signed in and is closed after the test")
    void shouldOpenSeparateGuestContextAndCloseIt() {
        GuestSample.OPENED.clear();
        EngineExecutionResults results = run(GuestSample.class);

        assertEquals(
                List.of("true", "about:blank", "true", List.of("1:open"), List.of("1:removed")),
                List.of(
                        values(results, "separate").getFirst(),
                        values(results, "url").getFirst(),
                        String.valueOf(GuestSample.OPENED.getFirst().isClosed()),
                        values(results, "reported.session"),
                        values(results, "removed.session")
                ),
                "Guest session shared the context of the test, was not blank or was left open after the test"
        );
    }

    @Test
    @DisplayName("A user session is signed in as the @User user in a separate context, and both are cleaned up after the test")
    void shouldSignUserInAndCleanUp() {
        UserSample.OPENED.clear();
        EngineExecutionResults results = run(UserSample.class);
        String username = values(results, "username").getFirst();

        assertEquals(
                List.of(MyTravelsPage.URL, "about:blank", "auth=false,api=false", "true"),
                List.of(
                        values(results, "url").getFirst(),
                        values(results, "main").getFirst(),
                        existence(username),
                        String.valueOf(UserSample.OPENED.getFirst().isClosed())
                ),
                "User session was not signed in on its own page, touched the main page or left the context or the user after the test"
        );
    }

    @Test
    @DisplayName("A failed sign-in fails the test and still closes the opened context and removes the user")
    void shouldCloseContextWhenSignInFails() {
        EngineExecutionResults results = run(FailingSignIn.class);
        String username = values(results, "username").getFirst();

        assertEquals(
                List.of(AssertionFailedError.class, "1", GONE, List.of("0:open"), List.of("0:removed")),
                List.of(cause(results), values(results, "contexts.after").getFirst(), existence(username),
                        values(results, "reported.session"), values(results, "removed.session")),
                "Failed sign-in did not fail with an assertion, left the session context open or left the user"
        );
    }

    @Test
    @DisplayName("Every @User parameter of a test gets its own user, each session is signed in as its own user, and all of them are cleaned up")
    void shouldGiveEachUserParameterItsOwnUserAndSession() {
        EngineExecutionResults results = run(TwoSessions.class);
        List<String> usernames = values(results, "username");

        assertEquals(
                List.of(3, List.of(MyTravelsPage.URL, MyTravelsPage.URL), List.of("1"), List.of(GONE, GONE, GONE),
                        List.of("1:open", "2:open"), List.of("1:removed", "2:removed")),
                List.of(
                        (int) usernames.stream().distinct().count(),
                        values(results, "url"),
                        values(results, "contexts.after"),
                        usernames.stream().map(username -> existence(username)).toList(),
                        values(results, "reported.session"),
                        values(results, "removed.session")
                ),
                "Parameters did not get three distinct users, were not signed in or left a context or a user after the test"
        );
    }

    @Test
    @DisplayName("A failed sign-in leaves the trace of the session context in the folder of the test")
    void shouldKeepTraceOfSessionContextWhenSignInFails() {
        Instant started = Instant.now();
        EngineExecutionResults results = run(FailingSignIn.class);

        assertEquals(
                List.of(1L, 1),
                List.of(results.testEvents().failed().count(), TraceFiles.written(FailingSignIn.class, "trace-session-0.zip", started).size()),
                "Failed sign-in did not fail exactly one test or did not leave a fresh trace of the session context"
        );
    }

    @Test
    @DisplayName("A passed test leaves no trace of the session context")
    void shouldNotKeepTraceOfSessionContextWhenTestPasses() {
        Instant started = Instant.now();
        EngineExecutionResults results = run(PassingSample.class);

        assertEquals(
                List.of(1L, 0L, 0),
                List.of(
                        results.testEvents().succeeded().count(),
                        results.testEvents().failed().count(),
                        TraceFiles.written(PassingSample.class, "trace-session-0.zip", started).size()
                ),
                "Passed sample did not pass exactly once or left a fresh trace of the session context"
        );
    }

    @Test
    @DisplayName("A session parameter of a class-level method fails with a parameter resolution error")
    void shouldFailSessionOnClassLevelMethod() {
        assertEquals(
                List.of(ParameterResolutionException.class, "A session is supported only on a parameter of the test method"),
                containerFailure(run(SessionOnBeforeAll.class)),
                "Session on a class-level method did not fail with the expected error"
        );
    }

    @Test
    @DisplayName("A user session without UserExtension fails with a parameter resolution error that names the extension and opens no context")
    void shouldFailUserSessionWithoutUserExtension() {
        Instant started = Instant.now();
        EngineExecutionResults results = run(WithoutUserExtension.class);

        assertEquals(
                List.of(ParameterResolutionException.class, "@User needs UserExtension, which creates the user before the test", "0", 0),
                List.of(
                        failure(results).get(0),
                        failure(results).get(1),
                        values(results, "contexts.after").getFirst(),
                        TraceFiles.written(WithoutUserExtension.class, "trace-session-0.zip", started).size()
                ),
                "Missing UserExtension did not fail with the expected error or opened a session context"
        );
    }

    @Test
    @DisplayName("UserSession without @User fails with a parameter resolution error and opens no context")
    void shouldFailUserSessionWithoutUser() {
        EngineExecutionResults results = run(UserSessionWithoutUser.class);

        assertEquals(
                List.of(ParameterResolutionException.class, "UserSession needs @User, use GuestSession for a session without a user", "1"),
                List.of(failure(results).get(0), failure(results).get(1), values(results, "contexts.after").getFirst()),
                "UserSession without @User did not fail with the expected error or opened a session context"
        );
    }

    @Test
    @DisplayName("UserSession without @Session has no resolver, opens no context and creates no user")
    void shouldFailUserSessionWithoutSessionAnnotation() {
        EngineExecutionResults results = run(UserSessionWithoutSession.class);

        assertEquals(
                List.of(ParameterResolutionException.class, true, "1", "false"),
                List.of(
                        failure(results).get(0),
                        String.valueOf(failure(results).get(1)).startsWith("No ParameterResolver registered for parameter"),
                        values(results, "contexts.after").getFirst(),
                        values(results, "users.created").getFirst()
                ),
                "UserSession without @Session did not fail without a resolver, opened a session context or created a user"
        );
    }

    @Test
    @DisplayName("@Session on a parameter that is not a session fails the test instead of being ignored")
    void shouldFailSessionAnnotationOnWrongType() {
        EngineExecutionResults results = run(SessionOnWrongType.class);

        assertEquals(
                List.of(ParameterResolutionException.class, "@Session is allowed only on UserSession or GuestSession, found on Page", "0"),
                List.of(failure(results).get(0), failure(results).get(1), values(results, "contexts.after").getFirst()),
                "@Session on a Page parameter did not fail with the expected error or opened a context"
        );
    }

    @Test
    @DisplayName("@Session on a TestUser fails the test and creates no user")
    void shouldFailSessionAnnotationOnTestUser() {
        EngineExecutionResults results = run(SessionOnTestUser.class);

        assertEquals(
                List.of(ParameterResolutionException.class, "@Session is allowed only on UserSession or GuestSession, found on TestUser", "false"),
                List.of(failure(results).get(0), failure(results).get(1), values(results, "users.created").getFirst()),
                "@Session on a TestUser did not fail with the expected error or created a user"
        );
    }

    @Test
    @DisplayName("GuestSession without @Session has no resolver and opens no context")
    void shouldFailGuestSessionWithoutSessionAnnotation() {
        EngineExecutionResults results = run(GuestSessionWithoutSession.class);

        assertEquals(
                List.of(ParameterResolutionException.class, true, "1"),
                List.of(
                        failure(results).get(0),
                        String.valueOf(failure(results).get(1)).startsWith("No ParameterResolver registered for parameter"),
                        values(results, "contexts.after").getFirst()
                ),
                "GuestSession without @Session did not fail without a resolver or opened a session context"
        );
    }

    @Test
    @DisplayName("GuestSession with @User fails with a parameter resolution error and creates neither a user nor a context")
    void shouldFailGuestSessionWithUser() {
        EngineExecutionResults results = run(GuestSessionWithUser.class);

        assertEquals(
                List.of(ParameterResolutionException.class, "@User is not allowed on GuestSession, a guest has no user", "1", "false"),
                List.of(
                        failure(results).get(0),
                        failure(results).get(1),
                        values(results, "contexts.after").getFirst(),
                        values(results, "users.created").getFirst()
                ),
                "GuestSession with @User did not fail with the expected error, opened a session context or created a user"
        );
    }

    @Test
    @DisplayName("A session that asks for stubs answers the registered operation in its own context only")
    void shouldAnswerStubbedOperationInSessionContextOnly() {
        EngineExecutionResults results = run(StubbedGuest.class);
        List<Throwable> failures = results.testEvents().failed().stream()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow())
                .toList();

        assertEquals(
                List.of("true", StubbedGuest.RESPONSE, "true"),
                List.of(
                        values(results, "stubs").stream().findFirst().orElse("none"),
                        values(results, "session.answer").stream().findFirst().orElse("none"),
                        String.valueOf(!StubbedGuest.RESPONSE.equals(values(results, "main.answer").stream().findFirst().orElse("none")))
                ),
                "Session stubs were missing, did not answer in the session or answered in the context of the test too; the sample failed with " + failures
        );
    }

    @Test
    @DisplayName("A session that does not ask for stubs has none")
    void shouldGiveNoStubsUnlessAsked() {
        assertEquals(
                "false",
                values(run(UnstubbedGuest.class), "stubs").getFirst(),
                "A session that did not ask for stubs got them"
        );
    }

    @Test
    @DisplayName("A test that asks for GqlStubs twice fails with a parameter resolution error")
    void shouldFailOnTwoStubsParameters() {
        assertEquals(
                List.of(ParameterResolutionException.class, "GqlStubs may be asked only once, the stubs of an additional session come from @Session(useStubs = true) in stubs() of the session"),
                failure(run(TwoStubs.class)),
                "Two GqlStubs parameters did not fail with the expected error"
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

    private static Class<?> cause(EngineExecutionResults results) {
        return failed(results).getCause().getClass();
    }

    private static List<Object> containerFailure(EngineExecutionResults results) {
        Throwable failure = results.containerEvents().failed().stream()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow())
                .findFirst()
                .orElseThrow();
        return List.of(failure.getClass(), failure.getMessage());
    }

    private static List<Object> failure(EngineExecutionResults results) {
        Throwable failure = failed(results);
        return List.of(failure.getClass(), failure.getMessage());
    }

    /**
     * Returns the failure of the only failed test, so a probe cannot pass on a sample that did not run or that failed more than once.
     */
    private static Throwable failed(EngineExecutionResults results) {
        List<Throwable> failures = results.testEvents().failed().stream()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow())
                .toList();
        if (failures.size() != 1) {
            throw new IllegalStateException("The sample must fail exactly one test but failed " + failures.size());
        }
        return failures.getFirst();
    }

    private static List<String> values(EngineExecutionResults results, String key) {
        return results.allEvents().reportingEntryPublished().stream()
                .map(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs())
                .filter(pairs -> pairs.containsKey(key))
                .map(pairs -> pairs.get(key))
                .toList();
    }

    private static String existence(String username) {
        return "auth=" + AuthUserRepository.userExists(username) + ",api=" + ApiUserRepository.userExists(username);
    }

    /**
     * Sample test that registers an operation in the stubs of a guest session and asks for it from the page of the session and from the page of the test.
     */
    @ProbeTarget
    @UiTest
    static class StubbedGuest {

        static final String RESPONSE = "{\"data\":{\"feed\":[41]}}";

        @Test
        void body(Page page, @Session(useStubs = true) GuestSession guest, TestReporter reporter) {
            reporter.publishEntry("stubs", String.valueOf(guest.stubs().isPresent()));
            guest.stubs().orElseThrow().register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
            reporter.publishEntry("session.answer", ask(guest.page()));
            reporter.publishEntry("main.answer", ask(page));
        }

        private static String ask(Page page) {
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
                            return await response.text();
                        } catch (error) {
                            return 'not answered by the backend';
                        }
                    }
                    """,
                    TestConfig.apiUrl() + "/graphql"
            ));
        }
    }

    /**
     * Sample test with a guest session that does not ask for stubs.
     */
    @ProbeTarget
    @UiTest
    static class UnstubbedGuest {

        @Test
        void body(@Session GuestSession guest, TestReporter reporter) {
            reporter.publishEntry("stubs", String.valueOf(guest.stubs().isPresent()));
        }
    }

    /**
     * Sample test that asks for the stubs of its context twice.
     */
    @ProbeTarget
    @UiTest
    static class TwoStubs {

        @Test
        void body(GqlStubs first, GqlStubs second) {
        }
    }

    /**
     * Sample test that passes with a guest session, so its session trace must not be kept.
     */
    @ProbeTarget
    @UiTest
    static class PassingSample {

        @Test
        void body(@Session GuestSession guest) {
        }
    }

    /**
     * Sample test that asks for a guest session next to the page of the test.
     */
    @ProbeTarget
    @ExtendWith(ContextsProbe.class)
    @UiTest
    static class GuestSample {

        static final List<Page> OPENED = new CopyOnWriteArrayList<>();

        @Test
        void body(Page page, @Session GuestSession guest, TestReporter reporter) {
            OPENED.add(guest.page());
            reporter.publishEntry("separate", String.valueOf(guest.page().context() != page.context()));
            reporter.publishEntry("url", guest.page().url());
        }
    }

    /**
     * Sample test that asks for a user session next to the page of the test.
     */
    @ProbeTarget
    @UiTest
    static class UserSample {

        static final List<Page> OPENED = new CopyOnWriteArrayList<>();

        @Test
        void body(Page page, @Session @User UserSession session, TestReporter reporter) {
            OPENED.add(session.page());
            reporter.publishEntry("username", session.user().username());
            reporter.publishEntry("url", session.page().url());
            reporter.publishEntry("main", page.url());
        }
    }

    /**
     * Sample test whose user is removed before the session signs in, so the sign-in fails.
     */
    @ProbeTarget
    @ExtendWith(ContextsProbe.class)
    @UiTest
    @ExtendWith(RemoveUser.class)
    static class FailingSignIn {

        @Test
        void body(@Session @User UserSession session) {
        }
    }

    /**
     * Sample test with a plain user and two user sessions.
     */
    @ProbeTarget
    @ExtendWith(ContextsProbe.class)
    @UiTest
    static class TwoSessions {

        @Test
        void body(@User TestUser plain, @Session @User UserSession first, @Session @User UserSession second, TestReporter reporter) {
            reporter.publishEntry("username", plain.username());
            reporter.publishEntry("username", first.user().username());
            reporter.publishEntry("username", second.user().username());
            reporter.publishEntry("url", first.page().url());
            reporter.publishEntry("url", second.page().url());
        }
    }

    /**
     * Reports the session decorators before cleanup and their removal and the browser context count after cleanup.
     */
    static final class ContextsProbe implements AfterTestExecutionCallback, AfterEachCallback {

        @Override
        public void afterTestExecution(ExtensionContext context) {
            sessions(context).forEach(index -> {
                AllureSessionFixture<?> fixture = fixture(context, index);
                context.publishReportEntry(
                        "reported.session",
                        index + ":" + (fixture == null ? "missing" : fixture.session() != null ? "open" : "empty")
                );
            });
        }

        @Override
        public void afterEach(ExtensionContext context) {
            sessions(context).forEach(index -> context.publishReportEntry(
                    "removed.session",
                    index + ":" + (fixture(context, index) == null ? "removed" : "retained")
            ));
            context.publishReportEntry("contexts.after", String.valueOf(BrowserExtension.getOrCreateBrowser(context).contexts().size()));
        }

        private static List<Integer> sessions(ExtensionContext context) {
            return context.getTestMethod().stream()
                    .flatMap(method -> IntStream.range(0, method.getParameterCount())
                            .filter(index -> method.getParameters()[index].isAnnotationPresent(Session.class))
                            .boxed())
                    .toList();
        }

        private static AllureSessionFixture<?> fixture(ExtensionContext context, int index) {
            return context.getStore(ExtensionContext.Namespace.create(SessionExtension.class))
                    .get("session-" + index, AllureSessionFixture.class);
        }
    }

    /**
     * Removes the created user from both databases, so that signing in as it fails.
     */
    static final class RemoveUser implements BeforeTestExecutionCallback {

        @Override
        public void beforeTestExecution(ExtensionContext context) {
            List<?> fixtures = context.getStore(ExtensionContext.Namespace.create(UserExtension.class))
                    .get(context.getUniqueId(), List.class);
            String username = ((UserFixture) fixtures.getFirst()).user().username();
            context.publishReportEntry("username", username);
            AuthUserRepository.deleteUser(username);
            ApiUserRepository.deleteUser(username);
        }
    }

    /**
     * Sample class that asks for a session in a class-level method.
     */
    @ProbeTarget
    @UiTest
    static class SessionOnBeforeAll {

        @BeforeAll
        static void prepare(@Session GuestSession guest) {
        }

        @Test
        void body() {
        }
    }

    /**
     * Sample test that asks for a user session but registers no user extension.
     */
    @ProbeTarget
    @Tag("ui")
    @ExtendWith({ContextsProbe.class, SessionExtension.class})
    static class WithoutUserExtension {

        @Test
        void body(@Session @User UserSession session) {
        }
    }

    /**
     * Sample test that asks for a user session without {@code @User}.
     */
    @ProbeTarget
    @ExtendWith(ContextsProbe.class)
    @UiTest
    static class UserSessionWithoutUser {

        @Test
        void body(@Session UserSession session) {
        }
    }

    /**
     * Sample test that asks for a user session with {@code @User} but without {@code @Session}, so nothing may open a context or create a user for it.
     */
    @ProbeTarget
    @ExtendWith({ContextsProbe.class, UsersProbe.class})
    @UiTest
    static class UserSessionWithoutSession {

        @Test
        void body(@User UserSession session) {
        }
    }

    /**
     * Sample test that puts {@code @Session} on a parameter that is not a session, which another resolver would silently accept.
     */
    @ProbeTarget
    @ExtendWith(ContextsProbe.class)
    @UiTest
    static class SessionOnWrongType {

        @Test
        void body(@Session GuestSession guest, @Session Page page) {
        }
    }

    /**
     * Sample test that puts {@code @Session} on a {@code TestUser}, for which no user may be created.
     */
    @ProbeTarget
    @UiTest
    @ExtendWith(UsersCreatedProbe.class)
    static class SessionOnTestUser {

        @Test
        void body(@Session @User TestUser user) {
        }
    }

    /**
     * Sample test that asks for a guest session without {@code @Session}, so nothing may open a context for it.
     */
    @ProbeTarget
    @ExtendWith(ContextsProbe.class)
    @UiTest
    static class GuestSessionWithoutSession {

        @Test
        void body(GuestSession guest) {
        }
    }

    /**
     * Sample test that asks for a guest session with {@code @User}, which the user extension must not answer with a user.
     */
    @ProbeTarget
    @ExtendWith({ContextsProbe.class, UsersProbe.class})
    @UiTest
    static class GuestSessionWithUser {

        @Test
        void body(@Session @User GuestSession guest) {
        }
    }

    /**
     * Reports whether the user extension has created any user, read in {@code afterEach} before the user extension removes them, so it also sees a test that failed in {@code beforeEach}.
     */
    static final class UsersCreatedProbe implements AfterEachCallback {

        @Override
        public void afterEach(ExtensionContext context) {
            context.publishReportEntry(
                    "users.created",
                    String.valueOf(context.getStore(ExtensionContext.Namespace.create(UserExtension.class)).get(context.getUniqueId(), List.class) != null)
            );
        }
    }

    /**
     * Reports whether the user extension has created any user for the sample test.
     */
    static final class UsersProbe implements BeforeTestExecutionCallback {

        @Override
        public void beforeTestExecution(ExtensionContext context) {
            context.publishReportEntry(
                    "users.created",
                    String.valueOf(context.getStore(ExtensionContext.Namespace.create(UserExtension.class)).get(context.getUniqueId(), List.class) != null)
            );
        }
    }
}
