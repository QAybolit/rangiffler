package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that {@link StubOperation} answers a request with its JSON the way the frontend on another origin can read it, using a fake route.
 */
@DisplayName("StubOperation answers a request with a fixed JSON")
class StubOperationTest {

    @Test
    @DisplayName("Answers with the response as JSON and the status 200")
    void shouldAnswerWithResponse() {
        Route.FulfillOptions options = answer(new StubOperation("GetPeople", "{\"users\":[17]}"));
        assertEquals(
                "200 application/json {\"users\":[17]}",
                options.status + " " + options.contentType + " " + options.body,
                "The request was not answered with the response as JSON"
        );
    }

    @Test
    @DisplayName("Lets the frontend origin read the answer")
    void shouldAllowFrontendOrigin() {
        assertEquals(
                TestConfig.frontUrl(),
                answer(new StubOperation("GetPeople", "{}")).headers.get("Access-Control-Allow-Origin"),
                "The answer did not allow the origin of the frontend, so the browser would block it"
        );
    }

    @Test
    @DisplayName("Tells the name of its operation")
    void shouldTellName() {
        assertEquals("GetFriends", new StubOperation("GetFriends", "{}").name(), "The operation did not tell the name it was given");
    }

    private static Route.FulfillOptions answer(StubOperation operation) {
        AtomicReference<Route.FulfillOptions> options = new AtomicReference<>();
        operation.accept((Route) Proxy.newProxyInstance(
                Route.class.getClassLoader(),
                new Class<?>[]{Route.class},
                (proxy, method, args) -> {
                    if (!method.getName().equals("fulfill")) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    options.set((Route.FulfillOptions) args[0]);
                    return null;
                }
        ));
        return options.get();
    }
}
