package io.student.rangiffler.data.fixture;

import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AllureResultsWriter;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("AllureSessionFixture reports session ownership")
class AllureSessionFixtureTest {

    @Test
    @DisplayName("Reports an opened session as passed")
    void shouldReportOpeningAsPassed() {
        assertEquals(
                Status.PASSED,
                reported(fixture -> fixture.create(), () -> {}, () -> {}).getFirst().getBefores().getFirst().getStatus(),
                "The opened session was not reported as passed"
        );
    }

    @Test
    @DisplayName("Names the closing fixture after the session")
    void shouldNameClosingFixture() {
        assertEquals(
                "Close session walrus-31",
                reported(fixture -> fixture.close(), () -> {}, () -> {}).getFirst().getAfters().getFirst().getName(),
                "The closing fixture did not identify the session"
        );
    }

    @Test
    @DisplayName("Reports the failure to open the session")
    void shouldReportOpeningFailure() {
        assertEquals(
                "Cannot open walrus-31",
                reported(fixture -> failure(fixture::create), () -> {
                    throw new IllegalStateException("Cannot open walrus-31");
                }, () -> {}).getFirst().getBefores().getFirst().getStatusDetails().getMessage(),
                "The opening failure was not recorded"
        );
    }

    @Test
    @DisplayName("Reports the failure to close the session")
    void shouldReportClosingFailure() {
        assertEquals(
                Status.FAILED,
                reported(fixture -> failure(fixture::close), () -> {}, () -> {
                    throw new IllegalStateException("Cannot close walrus-31");
                }).getFirst().getAfters().getFirst().getStatus(),
                "The closing fixture was not marked failed"
        );
    }

    @Test
    @DisplayName("Returns the session of the wrapped fixture")
    void shouldReturnWrappedSession() {
        List<String> sessions = new ArrayList<>();
        reported(fixture -> sessions.add(fixture.session()), () -> {}, () -> {});
        assertEquals(List.of("walrus-31"), sessions, "The wrapped session was not returned");
    }

    private static void failure(Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("The session action did not fail");
    }

    private static List<TestResultContainer> reported(Consumer<AllureSessionFixture<String>> action, Runnable create, Runnable close) {
        List<TestResultContainer> containers = new ArrayList<>();
        AllureLifecycle lifecycle = new AllureLifecycle(new AllureResultsWriter() {
            @Override
            public void write(TestResult result) {
            }

            @Override
            public void write(TestResultContainer container) {
                containers.add(container);
            }

            @Override
            public void write(String source, InputStream attachment) {
            }
        });
        AllureExternalKey key = AllureExternalKey.random(AllureSessionFixtureTest.class);
        lifecycle.scheduleTest(key, new TestResult().setUuid(UUID.randomUUID().toString()).setName("probe"));
        AllureExternalKey scope = AllureExternalKey.random(AllureSessionFixtureTest.class);
        lifecycle.registerScope(scope);
        lifecycle.addTestToScope(scope, key);
        lifecycle.startTest(key);
        action.accept(new AllureSessionFixture<>(new SessionFixture<>() {
            @Override
            public String session() {
                return "walrus-31";
            }

            @Override
            public void create() {
                create.run();
            }

            @Override
            public void close() {
                close.run();
            }
        }, "walrus-31", scope, lifecycle));
        lifecycle.stopTest(key);
        lifecycle.writeTest(key);
        lifecycle.writeScope(scope);
        return containers;
    }
}
