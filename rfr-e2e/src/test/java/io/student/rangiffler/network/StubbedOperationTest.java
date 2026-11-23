package io.student.rangiffler.network;

import com.microsoft.playwright.Request;
import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks that {@link StubbedOperation} answers a request with the JSON of a resource file the way the frontend on another origin can read it, using a fake route.
 */
@DisplayName("StubbedOperation answers a request with the JSON of a resource file")
class StubbedOperationTest {

    @Test
    @DisplayName("Answers with the content of the file as JSON and the status 200")
    void shouldAnswerWithContentOfFile() {
        Route.FulfillOptions options = answer(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
        assertEquals(
                "200 application/json {\"data\":{\"feed\":[41]}}",
                options.status + " " + options.contentType + " " + options.body,
                "The request was not answered with the content of the file as JSON"
        );
    }

    @Test
    @DisplayName("Lets the frontend origin read the answer")
    void shouldAllowFrontendOrigin() {
        assertEquals(
                TestConfig.frontUrl(),
                answer(new StubbedOperation("GetFeed", "gql/GetFeedEmpty.json")).headers.get("Access-Control-Allow-Origin"),
                "The answer did not allow the origin of the frontend, so the browser would block it"
        );
    }

    @Test
    @DisplayName("Tells the name of its operation")
    void shouldTellName() {
        assertEquals("GetFriends", new StubbedOperation("GetFriends", "gql/GetFeed.json").name(), "The operation did not tell the name it was given");
    }

    @Test
    @DisplayName("Fails when the resource does not exist")
    void shouldFailOnMissingResource() {
        assertThrows(
                IllegalStateException.class,
                () -> new StubbedOperation("GetFeed", "gql/NoSuchOperation.json"),
                "A missing resource did not fail where the operation was created"
        );
    }

    @Test
    @DisplayName("Sends a request of another operation to the backend")
    void shouldSendAnotherOperationToBackend() {
        List<String> outcomes = new ArrayList<>();
        new StubbedOperation("GetFeed", "gql/GetFeed.json").accept(route("{\"operationName\":\"GetPeople\"}", outcomes));
        assertEquals(List.of("fallback"), outcomes, "A request of another operation was answered by the stub");
    }

    @Test
    @DisplayName("Sends a request without a body to the backend")
    void shouldSendRequestWithoutBodyToBackend() {
        List<String> outcomes = new ArrayList<>();
        new StubbedOperation("GetFeed", "gql/GetFeed.json").accept(route(null, outcomes));
        assertEquals(List.of("fallback"), outcomes, "A request without a body was answered by the stub");
    }

    private static Route.FulfillOptions answer(StubbedOperation operation) {
        AtomicReference<Route.FulfillOptions> options = new AtomicReference<>();
        operation.accept((Route) Proxy.newProxyInstance(
                Route.class.getClassLoader(),
                new Class<?>[]{Route.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "request" -> request("{\"operationName\":\"" + operation.name() + "\"}");
                    case "fulfill" -> {
                        options.set((Route.FulfillOptions) args[0]);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        ));
        return options.get();
    }

    private static Route route(String body, List<String> outcomes) {
        return (Route) Proxy.newProxyInstance(
                Route.class.getClassLoader(),
                new Class<?>[]{Route.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "request" -> request(body);
                    case "fallback" -> {
                        outcomes.add("fallback");
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    private static Request request(String body) {
        return (Request) Proxy.newProxyInstance(
                Request.class.getClassLoader(),
                new Class<?>[]{Request.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "url" -> TestConfig.apiUrl() + "/graphql";
                    case "postData" -> body;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
