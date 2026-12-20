package io.student.rangiffler.network.test;

import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.network.StubbedOperation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static io.student.rangiffler.network.test.PlaywrightFakes.route;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks that {@link StubbedOperation} answers a request with the JSON of a resource file the way the frontend on another origin can read it, using a fake route.
 */
@DisplayName("StubbedOperation answers a request with the JSON of a resource file")
class StubbedOperationTest {

    @Test
    @DisplayName("Answers with the content of the file as JSON and the status 200")
    void shouldAnswerWithContentOfFile() {
        Route.FulfillOptions options = answer(new StubbedOperation("GetFeed", "gql/GetFeed.json"));
        assertEquals(
                "200 application/json {\"data\":{\"feed\":[41]}}",
                options.status + " " + options.contentType + " " + options.body,
                "The request was not answered with the content of the file as JSON"
        );
    }

    @Test
    @DisplayName("Lets the frontend origin read the answer")
    void shouldAllowFrontendOrigin() {
        assertEquals(
                TestConfig.frontUrl(),
                answer(new StubbedOperation("GetFeed", "gql/GetFeedEmpty.json")).headers.get("Access-Control-Allow-Origin"),
                "The answer did not allow the origin of the frontend, so the browser would block it"
        );
    }

    @Test
    @DisplayName("Tells the name of its operation")
    void shouldTellName() {
        assertEquals("GetFriends", new StubbedOperation("GetFriends", "gql/GetFeed.json").name(), "The operation did not tell the name it was given");
    }

    @Test
    @DisplayName("Fails when the resource does not exist")
    void shouldFailOnMissingResource() {
        assertThrows(
                IllegalStateException.class,
                () -> new StubbedOperation("GetFeed", "gql/NoSuchOperation.json"),
                "A missing resource did not fail where the operation was created"
        );
    }

    private static Route.FulfillOptions answer(StubbedOperation operation) {
        AtomicReference<Route.FulfillOptions> options = new AtomicReference<>();
        operation.accept(route("{\"operationName\":\"" + operation.name() + "\"}", options::set));
        return options.get();
    }
}
