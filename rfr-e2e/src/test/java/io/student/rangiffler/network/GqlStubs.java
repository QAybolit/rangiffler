package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Route;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.GqlErrorType;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The GraphQL operations of the API that a test handles itself in a browser context; the other requests of the context go to the backend as they are.
 */
public final class GqlStubs implements AutoCloseable {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final List<GqlOperation> operations;

    /**
     * Starts to watch the GraphQL endpoint of the API in the context, handling nothing until an operation is registered.
     */
    public GqlStubs(BrowserContext context) {
        this.operations = new CopyOnWriteArrayList<>();
        context.route(TestConfig.apiUrl() + "/graphql", this::answer);
    }

    /**
     * Makes the context hand the requests of the operation to it; an operation of the same name registered before is replaced.
     */
    public GqlStubs register(GqlOperation operation) {
        operations.removeIf(registered -> registered.name().equals(operation.name()));
        operations.add(operation);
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
     * Forgets every registered operation, so the context passes all requests to the backend again; requests still waiting are lost with the context, which the browser closes after the test, and the route itself is left to it too.
     */
    @Override
    public void close() {
        operations.clear();
    }

    private void answer(Route route) {
        if (route.request().postData() == null) {
            route.fallback();
            return;
        }
        GqlRequest request = new GqlRequest(route.request());
        operations.stream()
                .filter(operation -> request.isOperation(operation.name()))
                .findFirst()
                .ifPresentOrElse(operation -> operation.accept(route), route::fallback);
    }
}
