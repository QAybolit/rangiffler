package io.student.rangiffler.network;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;
import tools.jackson.core.JacksonException;

import java.util.List;

import static io.student.rangiffler.network.GqlJson.MAPPER;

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
     * Sends the request to the backend and gives the browser the real response with the value at the JSON path replaced, so the status and the headers stay the real ones; when anything fails, such as a response that is not JSON, a path that finds no value or a request that cannot be fetched, the request is aborted instead of left waiting and the exception names the operation, the path and the reason, so the test fails with it in the next call of Playwright instead of passing on the real data.
     */
    @Override
    public void accept(Route route) {
        try {
            patch(route);
        } catch (RuntimeException e) {
            throw aborted(route, new IllegalStateException("The operation " + operation + " cannot patch the value at the path " + path + ": " + e.getMessage(), e));
        } catch (Error e) {
            throw aborted(route, e);
        }
    }

    private void patch(Route route) {
        APIResponse response = route.fetch();
        String body = response.text();
        try {
            MAPPER.readTree(body);
        } catch (JacksonException e) {
            throw new IllegalStateException("the response is not JSON", e);
        }
        if (found(body).isEmpty()) {
            throw new IllegalStateException("the path finds no value in the response");
        }
        route.fulfill(new Route.FulfillOptions().setResponse(response).setBody(JsonPath.parse(body).set(path, value).jsonString()));
    }

    private static <T extends Throwable> T aborted(Route route, T failure) {
        try {
            route.abort();
        } catch (RuntimeException abortFailure) {
            failure.addSuppressed(abortFailure);
        }
        return failure;
    }

    private List<String> found(String body) {
        List<String> paths = JsonPath.using(Configuration.defaultConfiguration().addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS))
                .parse(body)
                .read(path);
        return paths == null ? List.of() : paths;
    }
}
