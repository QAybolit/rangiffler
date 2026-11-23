package io.student.rangiffler.network;

import com.microsoft.playwright.Request;
import io.student.rangiffler.config.TestConfig;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A request of the frontend to the GraphQL API, seen through the Playwright request: it tells the name and the variables of the operation from the JSON body.
 */
final class GqlRequest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final JsonNode body;

    /**
     * Reads the body of the request and fails at once when it is not a named GraphQL operation sent to the API, so a wrong request is never taken for a right one later.
     */
    public GqlRequest(Request request) {
        this.body = body(request);
    }

    /**
     * Tells whether the request is the operation of this name; a request without a body is none, so it never counts as one.
     */
    static boolean isOperation(Request request, String operationName) {
        return request.postData() != null && new GqlRequest(request).isOperation(operationName);
    }

    /**
     * Tells whether the operation has this name.
     */
    public boolean isOperation(String operationName) {
        return operationName().equals(operationName);
    }

    /**
     * Returns the name of the operation.
     */
    public String operationName() {
        return body.path("operationName").stringValue();
    }

    /**
     * Returns the variables of the operation as a tree, or an empty object when the operation has none.
     */
    public JsonNode variables() {
        JsonNode variables = body.path("variables");
        return variables.isObject() ? variables : MAPPER.createObjectNode();
    }

    /**
     * Returns the variables of the operation converted to the given type.
     */
    public <T> T variables(Class<T> type) {
        return MAPPER.treeToValue(variables(), type);
    }

    private static JsonNode body(Request request) {
        String json = request.postData();
        if (!request.url().startsWith(TestConfig.apiUrl()) || json == null) {
            throw new IllegalStateException("The request to " + request.url() + " is not a GraphQL operation of the API");
        }
        JsonNode body;
        try {
            body = MAPPER.readTree(json);
        } catch (JacksonException e) {
            throw new IllegalStateException("The body of the request to " + request.url() + " is not JSON", e);
        }
        if (!body.isObject() || !body.path("operationName").isString()) {
            throw new IllegalStateException("The request to " + request.url() + " is not a named GraphQL operation");
        }
        return body;
    }
}
