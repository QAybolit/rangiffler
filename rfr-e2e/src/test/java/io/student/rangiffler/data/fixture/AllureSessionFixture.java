package io.student.rangiffler.data.fixture;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Status;
import io.qameta.allure.util.ResultsUtils;

/**
 * Reports opening and closing a session as Allure fixtures.
 */
public final class AllureSessionFixture<T> implements SessionFixture<T> {

    private final SessionFixture<T> origin;
    private final String name;
    private final AllureExternalKey scope;
    private final AllureLifecycle lifecycle;

    /**
     * Reports the session through the current Allure lifecycle.
     */
    public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope) {
        this(origin, name, scope, Allure.getLifecycle());
    }

    /**
     * Reports the session through the supplied Allure lifecycle.
     */
    public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope, AllureLifecycle lifecycle) {
        this.origin = origin;
        this.name = name;
        this.scope = scope;
        this.lifecycle = lifecycle;
    }

    @Override
    public T session() {
        return origin.session();
    }

    /**
     * Opens the session inside a before fixture.
     */
    @Override
    public void create() {
        AllureExternalKey key = AllureExternalKey.random(AllureSessionFixture.class);
        lifecycle.startBeforeFixture(scope, key, new FixtureResult().setName("Open session " + name));
        reported(key, origin::create);
    }

    /**
     * Closes the session inside an after fixture.
     */
    @Override
    public void close() {
        AllureExternalKey key = AllureExternalKey.random(AllureSessionFixture.class);
        lifecycle.startAfterFixture(scope, key, new FixtureResult().setName("Close session " + name));
        reported(key, origin::close);
    }

    private void reported(AllureExternalKey key, Runnable action) {
        try {
            action.run();
            lifecycle.updateFixture(key, fixture -> fixture.setStatus(Status.PASSED));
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
