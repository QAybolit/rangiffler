package io.student.rangiffler.data.fixture;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Status;
import io.qameta.allure.util.ResultsUtils;
import io.student.rangiffler.data.TestUser;

import java.util.function.Supplier;

/**
 * Reports the creation of the user of another fixture as an Allure before fixture and its removal as an after fixture.
 */
public final class AllureUserFixture implements UserFixture {

    private final UserFixture origin;
    private final AllureLifecycle lifecycle;
    private final AllureExternalKey scope;

    private AllureUserFixture(UserFixture origin, AllureLifecycle lifecycle, AllureExternalKey scope) {
        this.origin = origin;
        this.lifecycle = lifecycle;
        this.scope = scope;
    }

    /**
     * Creates the wrapped fixture inside a before fixture of the scope, which the Allure adapter of the test writes.
     */
    public static AllureUserFixture create(AllureExternalKey scope, Supplier<UserFixture> origin) {
        return create(scope, origin, Allure.getLifecycle());
    }

    static AllureUserFixture create(AllureExternalKey scope, Supplier<UserFixture> origin, AllureLifecycle lifecycle) {
        AllureExternalKey before = AllureExternalKey.random(AllureUserFixture.class);
        lifecycle.startBeforeFixture(scope, before, new FixtureResult().setName("Create user"));
        return new AllureUserFixture(reported(lifecycle, before, origin), lifecycle, scope);
    }

    @Override
    public TestUser user() {
        return origin.user();
    }

    /**
     * Closes the wrapped fixture inside an after fixture of the scope.
     */
    @Override
    public void close() {
        AllureExternalKey after = AllureExternalKey.random(AllureUserFixture.class);
        lifecycle.startAfterFixture(scope, after, new FixtureResult().setName("Delete user '" + origin.user().username() + "'"));
        reported(lifecycle, after, () -> {
            origin.close();
            return origin;
        });
    }

    /**
     * Runs the action inside the started fixture, stops the fixture and marks it passed, or failed with the failure of the action.
     */
    private static UserFixture reported(AllureLifecycle lifecycle, AllureExternalKey key, Supplier<UserFixture> action) {
        try {
            UserFixture result = action.get();
            lifecycle.updateFixture(key, fixture -> fixture.setStatus(Status.PASSED));
            return result;
        } catch (RuntimeException | Error failure) {
            lifecycle.updateFixture(key, fixture -> {
                fixture.setStatus(Status.FAILED);
                ResultsUtils.getStatusDetails(failure).ifPresent(fixture::setStatusDetails);
            });
            throw failure;
        } finally {
            lifecycle.stopFixture(key);
        }
    }
}
