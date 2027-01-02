package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.BrowserExtension;
import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.UserSession;
import io.qameta.allure.junitplatform.AllureJunitPlatform;
import io.student.rangiffler.data.fixture.AllureSessionFixture;
import io.student.rangiffler.data.fixture.BrowserSessionFixture;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.flow.SignIn;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Opens an additional browser context for every {@code @Session} parameter of the type {@code UserSession} or {@code GuestSession} of a test, records its trace, signs the {@code @User} user in through the UI, and closes the contexts after the test.
 */
public final class SessionExtension implements BeforeEachCallback, ParameterResolver, AfterTestExecutionCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(SessionExtension.class);

    private static final String SESSION = "session-";

    private static final String TRACE = "trace-";

    /**
     * Fails the test when {@code @Session} stands on a parameter of another type than {@code UserSession} or {@code GuestSession}, because the other resolver of that type would ignore the annotation and the test would run without the context it asks for.
     */
    @Override
    public void beforeEach(ExtensionContext context) {
        context.getTestMethod().stream()
                .flatMap(method -> Arrays.stream(method.getParameters()))
                .filter(parameter -> parameter.isAnnotationPresent(Session.class))
                .filter(parameter -> !parameter.getType().equals(UserSession.class) && !parameter.getType().equals(GuestSession.class))
                .findFirst()
                .ifPresent(parameter -> {
                    throw new ParameterResolutionException("@Session is allowed only on UserSession or GuestSession, found on " + parameter.getType().getSimpleName());
                });
    }

    /**
     * Supports a parameter only when it carries {@code @Session} and has the type {@code UserSession} or {@code GuestSession}, so a test names every additional browser context in its signature; a session parameter without the annotation has no resolver and JUnit rejects it.
     */
    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        Class<?> type = parameterContext.getParameter().getType();
        return parameterContext.isAnnotated(Session.class) && (type.equals(UserSession.class) || type.equals(GuestSession.class));
    }

    /**
     * Opens a context for the parameter and signs the user in when it is a {@code UserSession}; the user is looked up before the context is opened, so a missing user extension fails without opening anything.
     */
    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        validate(parameterContext, extensionContext);
        if (isGuest(parameterContext)) {
            BrowserSessionFixture guest = open(parameterContext, extensionContext, "guest");
            return new GuestSession(guest.session(), stubs(parameterContext, guest));
        }
        TestUser user = UserExtension.fixture(parameterContext, extensionContext).user();
        BrowserSessionFixture fixture = open(parameterContext, extensionContext, user.username());
        Optional<GqlStubs> stubs = stubs(parameterContext, fixture);
        new SignIn().signIn(fixture.session(), user.username(), user.password());
        return new UserSession(fixture.session(), user, stubs);
    }

    /**
     * Stops the traces of the session contexts in reverse order, keeping each only when the test failed; it runs before any {@code afterEach} callback, so the contexts are still open and the Allure test case is still running.
     */
    @Override
    public void afterTestExecution(ExtensionContext context) {
        release(context, TRACE, ContextTrace.class, trace -> trace.finish(context));
    }

    /**
     * Closes the contexts opened for the test in reverse order, keeping the first failure and suppressing the rest; it runs before the cleanup of {@code UserExtension} when it is registered after it, so a user is not removed while its browser is still open.
     */
    @Override
    public void afterEach(ExtensionContext context) {
        release(context, SESSION, AllureSessionFixture.class, AllureSessionFixture::close);
    }

    private static void validate(ParameterContext parameterContext, ExtensionContext extensionContext) {
        if (extensionContext.getTestMethod().filter(parameterContext.getDeclaringExecutable()::equals).isEmpty()) {
            throw new ParameterResolutionException("A session is supported only on a parameter of the test method");
        }
        boolean asked = parameterContext.isAnnotated(User.class);
        if (isGuest(parameterContext) && asked) {
            throw new ParameterResolutionException("@User is not allowed on GuestSession, a guest has no user");
        }
        if (!isGuest(parameterContext) && !asked) {
            throw new ParameterResolutionException("UserSession needs @User, use GuestSession for a session without a user");
        }
    }

    /**
     * Opens the context and registers it for closing before anything else can fail, then starts its trace before the sign-in, so a failed sign-in is recorded.
     */
    private static BrowserSessionFixture open(ParameterContext parameterContext, ExtensionContext extensionContext, String name) {
        int index = parameterContext.getIndex();
        BrowserSessionFixture fixture = new BrowserSessionFixture(
                () -> BrowserExtension.getOrCreateBrowser(extensionContext).newContext(PlaywrightOptions.contextOptions())
        );
        AllureSessionFixture<?> reported = new AllureSessionFixture<>(
                fixture,
                name,
                AllureJunitPlatform.scopeKey(extensionContext.getUniqueId())
        );
        extensionContext.getStore(NAMESPACE).put(SESSION + index, reported);
        reported.create();
        ThemeExtension.mode(extensionContext).ifPresent(mode -> ThemeExtension.apply(fixture.session().context(), mode));
        extensionContext.getStore(NAMESPACE).put(
                TRACE + index,
                ContextTrace.started(fixture.session().context(), "trace-session-" + index + ".zip", extensionContext.getDisplayName())
        );
        ContextTimeouts.apply(fixture.session().context());
        return fixture;
    }

    /**
     * Gives the session the stubs of its context only when {@code @Session} asks for them; the fixture closes them before the context.
     */
    private static Optional<GqlStubs> stubs(ParameterContext parameterContext, BrowserSessionFixture fixture) {
        return parameterContext.findAnnotation(Session.class).orElseThrow().useStubs()
                ? Optional.of(fixture.stubs())
                : Optional.empty();
    }

    private static boolean isGuest(ParameterContext parameterContext) {
        return parameterContext.getParameter().getType().equals(GuestSession.class);
    }

    /**
     * Takes the resources kept under {@code prefix} and the index of each parameter of the test method, from the last parameter to the first, and applies the action to every one that was opened; the first failure is thrown after all of them, the others are suppressed.
     */
    private static <T> void release(ExtensionContext context, String prefix, Class<T> type, Consumer<T> action) {
        RuntimeException failure = null;
        for (int index = context.getTestMethod().map(Method::getParameterCount).orElse(0) - 1; index >= 0; index--) {
            T resource = context.getStore(NAMESPACE).remove(prefix + index, type);
            if (resource != null) {
                try {
                    action.accept(resource);
                } catch (RuntimeException e) {
                    if (failure == null) {
                        failure = e;
                    } else {
                        failure.addSuppressed(e);
                    }
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
