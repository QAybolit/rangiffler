package io.student.rangiffler.network;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;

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
     * Sends the request to the backend and gives the browser the real response with the value at the JSON path replaced, so the status and the headers stay the real ones; when anything fails, such as a response that is empty or not JSON, a path that finds no value or a request that cannot be fetched, the failure names the operation, the path and the reason, and {@link GqlStubs} aborts the request, so the test never passes on the real data.
     */
    @Override
    public void accept(Route route) {
        try {
            patch(route);
        } catch (RuntimeException e) {
            throw new IllegalStateException(context() + ": " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), e);
        } catch (Error e) {
            e.addSuppressed(new IllegalStateException(context()));
            throw e;
        }
    }

    private void patch(Route route) {
        APIResponse response = route.fetch();
        String body = response.text();
        validate(body);
        if (found(body).isEmpty()) {
            throw new IllegalStateException("the path finds no value in the response");
        }
        route.fulfill(new Route.FulfillOptions().setResponse(response).setBody(JsonPath.parse(body).set(path, value).jsonString()));
    }

    private String context() {
        return "The operation " + operation + " cannot patch the value at the path " + path;
    }

    private static void validate(String body) {
        JsonNode tree;
        try {
            tree = MAPPER.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(body);
        } catch (JacksonException e) {
            throw new IllegalStateException("the response is not JSON", e);
        }
        if (tree.isMissingNode()) {
            throw new IllegalStateException("the response is empty");
        }
    }

    private List<String> found(String body) {
        List<String> paths = JsonPath.using(Configuration.defaultConfiguration().addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS))
                .parse(body)
                .read(path);
        return paths == null ? List.of() : paths;
    }
}
