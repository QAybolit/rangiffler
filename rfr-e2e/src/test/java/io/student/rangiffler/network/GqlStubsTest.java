package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that {@link GqlStubs} answers only the registered operations on the GraphQL endpoint of the API and forgets them on close, using a fake browser context and a fake route.
 */
@DisplayName("GqlStubs answers the registered GraphQL operations of a browser context")
class GqlStubsTest {

    private static final String API = TestConfig.apiUrl() + "/graphql";

    @Test
    @DisplayName("Watches only the GraphQL endpoint of the API")
    void shouldWatchGraphqlEndpoint() {
        AtomicReference<Object> url = new AtomicReference<>();
        new GqlStubs(context(url, new AtomicReference<>()));
        assertEquals(API, url.get(), "The stubs did not watch the GraphQL endpoint of the API");
    }

    @Test
    @DisplayName("Answers a registered operation with its response")
    void shouldAnswerRegisteredOperation() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
        assertEquals(
                List.of("fulfill:{\"data\":{\"feed\":[41]}}"),
                outcomes(handler.get(), "{\"operationName\":\"GetFeed\"}"),
                "The registered operation was not answered with its response"
        );
    }

    @Test
    @DisplayName("Answers an operation with the body of a resource file")
    void shouldReturnBodyOfResource() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).shouldReturnBody("GetFeed", "gql/GetFeedEmpty.json");
        assertEquals(
                List.of("fulfill:{\"data\":{\"feed\":[]}}"),
                outcomes(handler.get(), "{\"operationName\":\"GetFeed\"}"),
                "The operation was not answered with the body of the resource"
        );
    }

    @Test
    @DisplayName("Answers an operation with a GraphQL error of the given type and text")
    void shouldAnswerWithError() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).error("FriendshipAction", GqlErrorType.NOT_FOUND, "Cannot find \"bob\"");
        JsonMapper mapper = JsonMapper.builder().build();
        assertEquals(
                mapper.readTree("{\"errors\":[{\"message\":\"Cannot find \\\"bob\\\"\",\"extensions\":{\"classification\":\"NOT_FOUND\"}}]}"),
                mapper.readTree(outcomes(handler.get(), "{\"operationName\":\"FriendshipAction\"}").getFirst().substring("fulfill:".length())),
                "The operation was not answered with the error of the given type and text"
        );
    }

    @Test
    @DisplayName("Passes an operation without a stub to the backend")
    void shouldPassOperationWithoutStub() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
        assertEquals(
                List.of("fallback"),
                outcomes(handler.get(), "{\"operationName\":\"GetPeople\"}"),
                "An operation without a stub did not go to the backend"
        );
    }

    @Test
    @DisplayName("Passes a request without a body to the backend")
    void shouldPassRequestWithoutBody() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
        assertEquals(
                List.of("fallback"),
                outcomes(handler.get(), null),
                "A request without a body did not go to the backend"
        );
    }

    @Test
    @DisplayName("Forgets the registered operations on close")
    void shouldForgetOperationsOnClose() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        GqlStubs stubs = new GqlStubs(context(new AtomicReference<>(), handler)).register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
        stubs.close();
        assertEquals(
                List.of("fallback"),
                outcomes(handler.get(), "{\"operationName\":\"GetFeed\"}"),
                "An operation was still answered after the stubs were closed"
        );
    }

    @Test
    @DisplayName("Answers with the operation registered last when the name repeats")
    void shouldAnswerWithLastRegisteredOperation() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler))
                .register(new StubbedOperation("GetFeed", "gql/GetFeed.json"))
                .register(new StubbedOperation("GetFeed", "gql/GetFeedEmpty.json"));
        assertEquals(
                List.of("fulfill:{\"data\":{\"feed\":[]}}"),
                outcomes(handler.get(), "{\"operationName\":\"GetFeed\"}"),
                "The operation registered first answered instead of the one registered last"
        );
    }

    @Test
    @DisplayName("Holds the requests of a held operation until it is released")
    void shouldHoldRequestsUntilRelease() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).hold("GetFeed");
        assertEquals(
                List.of(),
                outcomes(handler.get(), "{\"operationName\":\"GetFeed\"}"),
                "A request of the held operation was answered or sent to the backend before the release"
        );
    }

    @Test
    @DisplayName("Sends the held request to the backend on release when the operation has no stub")
    void shouldSendHeldRequestToBackendOnRelease() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        HeldOperation held = new GqlStubs(context(new AtomicReference<>(), handler)).hold("GetFeed");
        List<String> outcomes = new ArrayList<>();
        handler.get().accept(route("{\"operationName\":\"GetFeed\"}", outcomes));
        held.release();
        assertEquals(List.of("fallback"), outcomes, "The held request did not go to the backend on release");
    }

    @Test
    @DisplayName("Sends the held request to the backend on release even when the operation had a stub")
    void shouldSendHeldRequestToBackendDespiteStub() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        GqlStubs stubs = new GqlStubs(context(new AtomicReference<>(), handler)).register(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
        HeldOperation held = stubs.hold("GetFeed");
        List<String> outcomes = new ArrayList<>();
        handler.get().accept(route("{\"operationName\":\"GetFeed\"}", outcomes));
        held.release();
        assertEquals(List.of("fallback"), outcomes, "The hold did not replace the stub or the request did not go to the backend");
    }

    @Test
    @DisplayName("Does not hold another operation")
    void shouldNotHoldAnotherOperation() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).hold("GetFeed");
        assertEquals(
                List.of("fallback"),
                outcomes(handler.get(), "{\"operationName\":\"GetPeople\"}"),
                "A request of another operation was held"
        );
    }

    @Test
    @DisplayName("Passes the requests that come after the release")
    void shouldPassRequestsAfterRelease() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        new GqlStubs(context(new AtomicReference<>(), handler)).hold("GetFeed").release();
        assertEquals(
                List.of("fallback"),
                outcomes(handler.get(), "{\"operationName\":\"GetFeed\"}"),
                "A request after the release was held again"
        );
    }

    @Test
    @DisplayName("Lets a request go only once when it is released twice")
    void shouldLetRequestGoOnceOnSecondRelease() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        HeldOperation held = new GqlStubs(context(new AtomicReference<>(), handler)).hold("GetFeed");
        List<String> outcomes = new ArrayList<>();
        handler.get().accept(route("{\"operationName\":\"GetFeed\"}", outcomes));
        held.release();
        held.release();
        assertEquals(List.of("fallback"), outcomes, "A request was let go more than once");
    }

    @Test
    @DisplayName("Gives the requests to the hold made last, which only its own release lets go")
    void shouldGiveRequestsToLastHold() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        GqlStubs stubs = new GqlStubs(context(new AtomicReference<>(), handler));
        HeldOperation first = stubs.hold("GetFeed");
        HeldOperation second = stubs.hold("GetFeed");
        List<String> outcomes = new ArrayList<>();
        handler.get().accept(route("{\"operationName\":\"GetFeed\"}", outcomes));
        first.release();
        List<String> afterFirst = List.copyOf(outcomes);
        second.release();
        assertEquals(
                List.of(List.of(), List.of("fallback")),
                List.of(afterFirst, outcomes),
                "The release of the earlier hold let a request of the later hold go"
        );
    }

    @Test
    @DisplayName("Stops holding the operations on close")
    void shouldStopHoldingOnClose() {
        AtomicReference<Consumer<Route>> handler = new AtomicReference<>();
        GqlStubs stubs = new GqlStubs(context(new AtomicReference<>(), handler));
        stubs.hold("GetFeed");
        stubs.close();
        assertEquals(
                List.of("fallback"),
                outcomes(handler.get(), "{\"operationName\":\"GetFeed\"}"),
                "A request was still held after the stubs were closed"
        );
    }

    private static List<String> outcomes(Consumer<Route> handler, String body) {
        List<String> outcomes = new ArrayList<>();
        handler.accept(route(body, outcomes));
        return outcomes;
    }

    private static BrowserContext context(AtomicReference<Object> url, AtomicReference<Consumer<Route>> handler) {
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

    private static Route route(String body, List<String> outcomes) {
        Request request = (Request) Proxy.newProxyInstance(
                Request.class.getClassLoader(),
                new Class<?>[]{Request.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "url" -> API;
                    case "postData" -> body;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
        return (Route) Proxy.newProxyInstance(
                Route.class.getClassLoader(),
                new Class<?>[]{Route.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "request" -> {
                            return request;
                        }
                        case "fulfill" -> outcomes.add("fulfill:" + ((Route.FulfillOptions) args[0]).body);
                        case "fallback" -> outcomes.add("fallback");
                        case "equals" -> {
                            return proxy == args[0];
                        }
                        case "hashCode" -> {
                            return System.identityHashCode(proxy);
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
                    return null;
                }
        );
    }
}
