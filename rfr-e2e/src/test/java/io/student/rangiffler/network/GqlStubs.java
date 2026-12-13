package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Route;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static io.student.rangiffler.network.GqlJson.MAPPER;

/**
 * The GraphQL operations of the API that a test handles itself in a browser context; the other requests of the context go to the backend as they are.
 */
public final class GqlStubs implements AutoCloseable {

    private final BrowserContext context;
    private final Consumer<Route> handler;
    private final Map<String, GqlOperation> operations;

    /**
     * Starts to watch the GraphQL endpoint of the API in the context, handling nothing until an operation is registered.
     */
    public GqlStubs(BrowserContext context) {
        this.context = context;
        this.handler = this::answer;
        this.operations = new ConcurrentHashMap<>();
        context.route(TestConfig.apiUrl() + "/graphql", handler);
    }

    /**
     * Makes the context hand the requests of the operation to it; whenever the handling of a request fails, the request is aborted instead of left waiting and the failure goes on, so the test fails with it in the next call of Playwright. An operation of the same name registered before is replaced.
     */
    public GqlStubs register(GqlOperation operation) {
        operations.put(operation.name(), operation);
        return this;
    }

    /**
     * Answers the operation with the JSON of a file in the test resources instead of the backend, replacing any operation registered under that name.
     */
    @Step("Stub the operation {operationName} with the body of {resource}")
    public GqlStubs shouldReturnBody(String operationName, String resource) {
        return register(new StubbedOperation(operationName, resource));
    }

    /**
     * Answers the operation with its real response in which the value at the JSON path is replaced; when that is impossible, because the path finds no value, the response is empty or not JSON or the request cannot be fetched, the failure names the operation, the path and the reason, and the request is aborted instead of left waiting.
     */
    @Step("Patch in the response of the operation {operation} the value at {path} with {value}")
    public GqlStubs shouldPatchBody(String operation, String path, Object value) {
        return register(new PatchedOperation(operation, path, value));
    }

    /**
     * Answers the operation with a GraphQL error of the given type and message, the way the backend does it: status 200 and an {@code errors} list the frontend reads the classification from.
     */
    @Step("Stub the operation {operationName} with the error {type}: {text}")
    public GqlStubs error(String operationName, GqlErrorType type, String text) {
        return register(new StubbedOperation(operationName, MAPPER.valueToTree(
                Map.of("errors", List.of(Map.of("message", text, "extensions", Map.of("classification", type.name()))))
        )));
    }

    /**
     * Makes the requests of the operation wait until {@code release()} of the returned object, which sends them to the backend; the hold replaces any operation registered under that name, as every registration does.
     */
    @Step("Hold the requests of the operation {operationName}")
    public HeldOperation hold(String operationName) {
        HeldOperation held = new HeldOperation(operationName);
        register(held);
        return held;
    }

    /**
     * Forgets every registered operation and removes its handler from the context, which its owners do before the context is closed, so the context passes all requests to the backend again; requests still waiting are lost with the context.
     */
    @Override
    public void close() {
        operations.clear();
        context.unroute(TestConfig.apiUrl() + "/graphql", handler);
    }

    private void answer(Route route) {
        try {
            handle(route);
        } catch (RuntimeException | Error e) {
            abort(route, e);
            throw e;
        }
    }

    private void handle(Route route) {
        if (route.request().postData() == null) {
            route.fallback();
            return;
        }
        Optional.ofNullable(operations.get(new GqlRequest(route.request()).operationName()))
                .ifPresentOrElse(operation -> operation.accept(route), route::fallback);
    }

    private static void abort(Route route, Throwable failure) {
        try {
            route.abort();
        } catch (RuntimeException | Error abortFailure) {
            failure.addSuppressed(abortFailure);
        }
    }
}
