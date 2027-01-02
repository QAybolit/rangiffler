package io.student.rangiffler.data.fixture;

import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AllureResultsWriter;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;
import io.student.rangiffler.data.TestUser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks on an Allure lifecycle of its own and a fake fixture that {@link AllureUserFixture} reports the creation and the removal of a user as Allure fixtures.
 */
@DisplayName("AllureUserFixture reports a user as Allure fixtures")
class AllureUserFixtureTest {

    @Test
    @DisplayName("Puts the creation of the user into a before fixture")
    void shouldPutCreationIntoBeforeFixture() {
        assertEquals(
                "made walrus-31",
                reported((lifecycle, scope) -> AllureUserFixture.create(scope, () -> fake(lifecycle, "walrus-31"), lifecycle))
                        .getFirst()
                        .getBefores()
                        .getFirst()
                        .getSteps()
                        .getFirst()
                        .getName(),
                "The creation was not reported inside a before fixture"
        );
    }

    @Test
    @DisplayName("Puts the removal of the user into an after fixture")
    void shouldPutRemovalIntoAfterFixture() {
        assertEquals(
                "removed puffin-58",
                reported((lifecycle, scope) -> AllureUserFixture.create(scope, () -> fake(lifecycle, "puffin-58"), lifecycle).close())
                        .getFirst()
                        .getAfters()
                        .getFirst()
                        .getSteps()
                        .getFirst()
                        .getName(),
                "The removal was not reported inside an after fixture"
        );
    }

    @Test
    @DisplayName("Marks the before fixture failed when the creation fails")
    void shouldMarkBeforeFixtureFailedWhenCreationFails() {
        assertEquals(
                Status.FAILED,
                reported((lifecycle, scope) -> {
                    try {
                        AllureUserFixture.create(scope, () -> {
                            throw new IllegalStateException("Auth database refused marmot-12");
                        }, lifecycle);
                    } catch (IllegalStateException expected) {
                        lifecycle.logStep(new StepResult().setName(expected.getMessage()));
                    }
                }).getFirst().getBefores().getFirst().getStatus(),
                "The before fixture of a failed creation was not failed"
        );
    }

    @Test
    @DisplayName("Marks the after fixture failed when the removal fails")
    void shouldMarkAfterFixtureFailedWhenRemovalFails() {
        assertEquals(
                Status.FAILED,
                reported((lifecycle, scope) -> {
                    AllureUserFixture fixture = AllureUserFixture.create(scope, () -> stubborn("ferret-94"), lifecycle);
                    try {
                        fixture.close();
                    } catch (IllegalStateException expected) {
                        lifecycle.logStep(new StepResult().setName(expected.getMessage()));
                    }
                }).getFirst().getAfters().getFirst().getStatus(),
                "The after fixture of a failed removal was not failed"
        );
    }

    @Test
    @DisplayName("Returns the user of the wrapped fixture")
    void shouldReturnUserOfWrappedFixture() {
        assertEquals(
                "badger-27",
                AllureUserFixture.create(
                        AllureExternalKey.random(AllureUserFixtureTest.class),
                        () -> stubborn("badger-27"),
                        new AllureLifecycle(writer(new ArrayList<>()))
                )
                        .user()
                        .username(),
                "The user of the wrapped fixture was not returned"
        );
    }

    private static UserFixture fake(AllureLifecycle lifecycle, String username) {
        lifecycle.logStep(new StepResult().setName("made " + username));
        return new UserFixture() {
            @Override
            public TestUser user() {
                return new TestUser(username, "s3cret-heron", List.of(), List.of(), List.of());
            }

            @Override
            public void close() {
                lifecycle.logStep(new StepResult().setName("removed " + username));
            }
        };
    }

    private static UserFixture stubborn(String username) {
        return new UserFixture() {
            @Override
            public TestUser user() {
                return new TestUser(username, "s3cret-heron", List.of(), List.of(), List.of());
            }

            @Override
            public void close() {
                throw new IllegalStateException("Api database kept " + username);
            }
        };
    }

    private static List<TestResultContainer> reported(BiConsumer<AllureLifecycle, AllureExternalKey> action) {
        List<TestResultContainer> containers = new ArrayList<>();
        AllureLifecycle lifecycle = new AllureLifecycle(writer(containers));
        AllureExternalKey key = AllureExternalKey.random(AllureUserFixtureTest.class);
        lifecycle.scheduleTest(key, new TestResult().setUuid(UUID.randomUUID().toString()).setName("probe"));
        AllureExternalKey scope = AllureExternalKey.random(AllureUserFixtureTest.class);
        lifecycle.registerScope(scope);
        lifecycle.addTestToScope(scope, key);
        lifecycle.startTest(key);
        action.accept(lifecycle, scope);
        lifecycle.stopTest(key);
        lifecycle.writeTest(key);
        lifecycle.writeScope(scope);
        return containers;
    }

    private static AllureResultsWriter writer(List<TestResultContainer> containers) {
        return new AllureResultsWriter() {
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
        };
    }
}
