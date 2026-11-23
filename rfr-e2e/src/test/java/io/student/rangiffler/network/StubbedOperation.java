package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/**
 * A GraphQL operation whose whole response the browser gets from a JSON file of the test resources instead of the answer of the backend.
 */
public final class StubbedOperation implements GqlOperation {

    private final String name;
    private final String response;

    /**
     * Reads the file at once, so a wrong path fails where the operation is created and not when the page asks for it; trailing whitespace of the file is dropped.
     */
    public StubbedOperation(String name, String resource) {
        this.name = name;
        this.response = read(resource);
    }

    /**
     * Takes the whole response as a ready JSON tree, for a response that has no file.
     */
    public StubbedOperation(String name, JsonNode response) {
        this.name = name;
        this.response = response.toString();
    }

    @Override
    public String name() {
        return name;
    }

    /**
     * Answers the request of its operation with the response and sends any other request to the backend; the frontend sits on another origin than the API, so the answer must allow it.
     */
    @Override
    public void accept(Route route) {
        if (!GqlRequest.isOperation(route.request(), name)) {
            route.fallback();
            return;
        }
        route.fulfill(new Route.FulfillOptions()
                .setStatus(200)
                .setContentType("application/json")
                .setHeaders(Map.of("Access-Control-Allow-Origin", TestConfig.frontUrl()))
                .setBody(response));
    }

    private static String read(String resource) {
        try (InputStream stream = StubbedOperation.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Cannot find the resource " + resource);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).stripTrailing();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read the resource " + resource, e);
        }
    }
}
