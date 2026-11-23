package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;

import java.util.Map;

/**
 * A GraphQL operation that the browser gets a fixed JSON answer for instead of the answer of the backend.
 */
public final class StubOperation implements GqlOperation {

    private final String name;
    private final String response;

    public StubOperation(String name, String response) {
        this.name = name;
        this.response = response;
    }

    @Override
    public String name() {
        return name;
    }

    /**
     * Answers the request with the response; the frontend sits on another origin than the API, so the answer must allow it.
     */
    @Override
    public void accept(Route route) {
        route.fulfill(new Route.FulfillOptions()
                .setStatus(200)
                .setContentType("application/json")
                .setHeaders(Map.of("Access-Control-Allow-Origin", TestConfig.frontUrl()))
                .setBody(response));
    }
}
