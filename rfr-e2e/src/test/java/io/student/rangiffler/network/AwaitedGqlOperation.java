package io.student.rangiffler.network;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import io.student.rangiffler.config.TestConfig;

/**
 * An action of a test together with the GraphQL operation that the page must answer after it, so a test goes on only when the data has really come.
 */
public final class AwaitedGqlOperation {

    private final Page page;
    private final String operationName;
    private final Runnable action;

    public AwaitedGqlOperation(Page page, String operationName, Runnable action) {
        this.page = page;
        this.operationName = operationName;
        this.action = action;
    }

    /**
     * Runs the action and waits for the response to the operation, failing when it does not come within the timeout of the page.
     */
    public void await() {
        page.waitForResponse(this::isAwaited, action);
    }

    private boolean isAwaited(Response response) {
        return response.url().equals(TestConfig.apiUrl() + "/graphql")
                && new GqlRequest(response.request()).isOperation(operationName);
    }
}
