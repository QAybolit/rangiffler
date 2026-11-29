package io.student.rangiffler.network.test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Response;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.network.AwaitedGqlOperation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that {@link AwaitedGqlOperation} runs the action and takes only the response to the operation of its name from the API.
 */
@DisplayName("AwaitedGqlOperation waits for the response to a GraphQL operation")
class AwaitedGqlOperationTest {

    private static final String API = TestConfig.apiUrl() + "/graphql";

    @Test
    @DisplayName("Runs the action")
    void shouldRunAction() {
        AtomicBoolean ran = new AtomicBoolean();
        new AwaitedGqlOperation(page(List.of(response(API, "{\"operationName\":\"GetFeed\"}"))), "GetFeed", () -> ran.set(true)).await();
        assertTrue(ran.get(), "The action was not run");
    }

    @Test
    @DisplayName("Takes the response to the operation of the given name")
    void shouldTakeResponseToOperation() {
        assertDoesNotThrow(
                () -> new AwaitedGqlOperation(page(List.of(response(API, "{\"operationName\":\"GetFeed\"}"))), "GetFeed", () -> { }).await(),
                "The response to the awaited operation was not taken"
        );
    }

    @Test
    @DisplayName("Skips the responses to other operations and takes the awaited one after them")
    void shouldSkipOtherOperations() {
        assertDoesNotThrow(
                () -> new AwaitedGqlOperation(
                        page(List.of(response(API, "{\"operationName\":\"GetFriends\"}"), response(API, "{\"operationName\":\"GetFeed\"}"))),
                        "GetFeed",
                        () -> { }
                ).await(),
                "The awaited response after another operation was not taken"
        );
    }

    @Test
    @DisplayName("Does not take the response to another operation")
    void shouldNotTakeAnotherOperation() {
        assertThrows(
                IllegalStateException.class,
                () -> new AwaitedGqlOperation(page(List.of(response(API, "{\"operationName\":\"GetFriends\"}"))), "GetFeed", () -> { }).await(),
                "The response to another operation was taken for the awaited one"
        );
    }

    @Test
    @DisplayName("Does not take the response of another host")
    void shouldNotTakeForeignHost() {
        assertThrows(
                IllegalStateException.class,
                () -> new AwaitedGqlOperation(page(List.of(response("http://127.0.0.1:1/graphql", "{\"operationName\":\"GetFeed\"}"))), "GetFeed", () -> { }).await(),
                "The response of another host was taken for the awaited one"
        );
    }

    private static Page page(List<Response> responses) {
        return (Page) Proxy.newProxyInstance(
                Page.class.getClassLoader(),
                new Class<?>[]{Page.class},
                (proxy, method, args) -> {
                    if (!method.getName().equals("waitForResponse")) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    @SuppressWarnings("unchecked")
                    Predicate<Response> predicate = (Predicate<Response>) args[0];
                    ((Runnable) args[args.length - 1]).run();
                    return responses.stream()
                            .filter(predicate)
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException("No awaited response came"));
                }
        );
    }

    private static Response response(String url, String body) {
        Request request = (Request) Proxy.newProxyInstance(
                Request.class.getClassLoader(),
                new Class<?>[]{Request.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "url" -> url;
                    case "postData" -> body;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
        return (Response) Proxy.newProxyInstance(
                Response.class.getClassLoader(),
                new Class<?>[]{Response.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "url" -> url;
                    case "request" -> request;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
