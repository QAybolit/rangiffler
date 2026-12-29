package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.util.Arrays;
import java.util.Optional;

/**
 * Gives a test the {@code GqlStubs} of its browser context, the one that {@code BrowserContextExtension} of Playwright creates for the test; the stubs live in the Store of the test and are closed after it, while the context is still open.
 */
public final class GqlStubsExtension implements ParameterResolver, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(GqlStubsExtension.class);

    /**
     * Takes the stubs out of the Store and closes them; it runs before the {@code afterEach} of Playwright, which closes the context, because {@code @UiTest} registers this extension after it.
     */
    @Override
    public void afterEach(ExtensionContext context) {
        Optional.ofNullable(context.getStore(NAMESPACE).remove(GqlStubs.class, GqlStubs.class)).ifPresent(GqlStubs::close);
    }

    /**
     * Supports a parameter of the type {@code GqlStubs}.
     */
    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType().equals(GqlStubs.class);
    }

    /**
     * Returns the stubs of the test, creating them on the first request, so a {@code @BeforeEach} method and the test share one object; outside a test the browser context does not exist yet, so the request fails.
     */
    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        if (extensionContext.getTestMethod().isEmpty()) {
            throw new ParameterResolutionException("GqlStubs is available only in a test method or a @BeforeEach method");
        }
        if (Arrays.stream(parameterContext.getDeclaringExecutable().getParameters()).filter(parameter -> parameter.getType().equals(GqlStubs.class)).count() > 1) {
            throw new ParameterResolutionException("GqlStubs may be asked only once, the stubs of an additional session come from @Session(useStubs = true) in stubs() of the session");
        }
        return extensionContext.getStore(NAMESPACE).computeIfAbsent(
                GqlStubs.class,
                key -> new GqlStubs(BrowserContextExtension.getOrCreateBrowserContext(extensionContext)),
                GqlStubs.class
        );
    }
}
