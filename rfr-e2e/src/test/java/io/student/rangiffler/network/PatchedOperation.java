package io.student.rangiffler.network;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;

import java.util.List;

/**
 * A GraphQL operation whose real response the browser gets with one value replaced, so a test changes what it needs and keeps the rest of the answer of the backend.
 */
public final class PatchedOperation implements GqlOperation {

    private final String operation;
    private final String path;
    private final Object value;

    public PatchedOperation(String operation, String path, Object value) {
        this.operation = operation;
        this.path = path;
        this.value = value;
    }

    @Override
    public String name() {
        return operation;
    }

    /**
     * Sends the request to the backend and gives the browser the real response with the value at the JSON path replaced, so the status and the headers stay the real ones; when anything fails, such as a path that finds no value or a body that is not JSON, the request is aborted instead of left waiting and the exception goes on, so the test fails with it in the next call of Playwright instead of passing on the real data.
     */
    @Override
    public void accept(Route route) {
        try {
            patch(route);
        } catch (RuntimeException e) {
            try {
                route.abort();
            } catch (RuntimeException abortFailure) {
                e.addSuppressed(abortFailure);
            }
            throw e;
        }
    }

    private void patch(Route route) {
        APIResponse response = route.fetch();
        String body = response.text();
        if (found(body).isEmpty()) {
            throw new IllegalStateException("The path " + path + " finds no value in the response of the operation " + operation);
        }
        route.fulfill(new Route.FulfillOptions().setResponse(response).setBody(JsonPath.parse(body).set(path, value).jsonString()));
    }

    private List<String> found(String body) {
        List<String> paths = JsonPath.using(Configuration.defaultConfiguration().addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS))
                .parse(body)
                .read(path);
        return paths == null ? List.of() : paths;
    }
}
