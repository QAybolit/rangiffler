package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.util.Arrays;

/**
 * Gives a test the {@code GqlStubs} of its browser context, the one that {@code BrowserContextExtension} of Playwright creates for the test; the stubs live in the Store of the test, which closes them, so every registered operation is forgotten after the test.
 */
public final class GqlStubsExtension implements ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(GqlStubsExtension.class);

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
