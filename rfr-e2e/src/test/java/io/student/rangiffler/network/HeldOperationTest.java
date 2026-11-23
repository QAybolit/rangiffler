package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that {@link HeldOperation} keeps only the requests of its own operation and sends everything else to the backend, using a fake route.
 */
@DisplayName("HeldOperation keeps only the requests of its operation")
class HeldOperationTest {

    @Test
    @DisplayName("Keeps a request of its operation until the release")
    void shouldKeepOwnRequestUntilRelease() {
        List<String> outcomes = new ArrayList<>();
        new GqlStubs(context()).hold("GetFeed").accept(route("{\"operationName\":\"GetFeed\"}", outcomes));
        assertEquals(List.of(), outcomes, "A request of the held operation went on before the release");
    }

    @Test
    @DisplayName("Sends a request of another operation to the backend")
    void shouldSendAnotherOperationToBackend() {
        List<String> outcomes = new ArrayList<>();
        new GqlStubs(context()).hold("GetFeed").accept(route("{\"operationName\":\"GetPeople\"}", outcomes));
        assertEquals(List.of("fallback"), outcomes, "A request of another operation was held");
    }

    @Test
    @DisplayName("Sends a request without a body to the backend")
    void shouldSendRequestWithoutBodyToBackend() {
        List<String> outcomes = new ArrayList<>();
        new GqlStubs(context()).hold("GetFeed").accept(route(null, outcomes));
        assertEquals(List.of("fallback"), outcomes, "A request without a body was held");
    }

    private static BrowserContext context() {
        return (BrowserContext) Proxy.newProxyInstance(
                BrowserContext.class.getClassLoader(),
                new Class<?>[]{BrowserContext.class},
                (proxy, method, args) -> {
                    if (!method.getName().equals("route")) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    return null;
                }
        );
    }

    private static Route route(String body, List<String> outcomes) {
        Request request = (Request) Proxy.newProxyInstance(
                Request.class.getClassLoader(),
                new Class<?>[]{Request.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "url" -> TestConfig.apiUrl() + "/graphql";
                    case "postData" -> body;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
        return (Route) Proxy.newProxyInstance(
                Route.class.getClassLoader(),
                new Class<?>[]{Route.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "request" -> request;
                    case "fallback" -> {
                        outcomes.add("fallback");
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
