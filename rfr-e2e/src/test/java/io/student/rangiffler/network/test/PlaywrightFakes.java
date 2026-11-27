package io.student.rangiffler.network.test;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Fake Playwright objects of the network tests, each answering only the calls a test needs and failing on any other; routes compare by identity, because the stubs keep them in lists.
 */
public final class PlaywrightFakes {

    private static final String API = TestConfig.apiUrl() + "/graphql";

    private PlaywrightFakes() {
    }

    /**
     * What happened to a fake route: it went on to the backend, or it was answered with a body.
     */
    public record Outcome(String kind, String body) {

        public static Outcome fallback() {
            return new Outcome("fallback", "");
        }

        public static Outcome fulfilled(String body) {
            return new Outcome("fulfill", body);
        }
    }

    public static Request request(String url, String body) {
        return (Request) Proxy.newProxyInstance(
                Request.class.getClassLoader(),
                new Class<?>[]{Request.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "url" -> url;
                    case "postData" -> body;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    /**
     * A route that never shows its request, for code that does not look at it, and that notes what happened to it.
     */
    public static Route route(List<Outcome> outcomes) {
        return route(null, () -> outcomes.add(Outcome.fallback()), options -> outcomes.add(Outcome.fulfilled(options.body)));
    }

    /**
     * A route whose request is a POST to the GraphQL endpoint of the API with this body, that notes what happened to it.
     */
    public static Route route(String body, List<Outcome> outcomes) {
        return route(request(API, body), () -> outcomes.add(Outcome.fallback()), options -> outcomes.add(Outcome.fulfilled(options.body)));
    }

    /**
     * A route whose request is a POST to the GraphQL endpoint of the API with this body, that hands the answer to the action and fails when the request goes on to the backend.
     */
    public static Route route(String body, Consumer<Route.FulfillOptions> onFulfill) {
        return route(request(API, body), () -> {
            throw new IllegalStateException("The request went to the backend instead of being answered");
        }, onFulfill);
    }

    public static BrowserContext context(AtomicReference<Object> url, AtomicReference<Consumer<Route>> handler) {
        return (BrowserContext) Proxy.newProxyInstance(
                BrowserContext.class.getClassLoader(),
                new Class<?>[]{BrowserContext.class},
                (proxy, method, args) -> {
                    if (!method.getName().equals("route")) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    url.set(args[0]);
                    @SuppressWarnings("unchecked")
                    Consumer<Route> routed = (Consumer<Route>) args[1];
                    handler.set(routed);
                    return null;
                }
        );
    }

    public static BrowserContext context() {
        return context(new AtomicReference<>(), new AtomicReference<>());
    }

    private static Route route(Request request, Runnable onFallback, Consumer<Route.FulfillOptions> onFulfill) {
        return (Route) Proxy.newProxyInstance(
                Route.class.getClassLoader(),
                new Class<?>[]{Route.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "request" -> {
                        if (request == null) {
                            throw new UnsupportedOperationException("request");
                        }
                        yield request;
                    }
                    case "fulfill" -> {
                        onFulfill.accept((Route.FulfillOptions) args[0]);
                        yield null;
                    }
                    case "fallback" -> {
                        onFallback.run();
                        yield null;
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
