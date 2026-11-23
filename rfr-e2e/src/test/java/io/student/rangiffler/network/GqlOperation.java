package io.student.rangiffler.network;

import com.microsoft.playwright.Route;

import java.util.function.Consumer;

/**
 * A GraphQL operation of the API that a test handles itself in the browser: it takes the intercepted request and decides what the page gets in return; {@link GqlStubs} hands it only the requests of its own name, so it never checks the name again.
 */
public interface GqlOperation extends Consumer<Route> {

    /**
     * Returns the name of the operation to handle, as the frontend sends it in {@code operationName}.
     */
    String name();
}
