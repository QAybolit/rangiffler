package io.student.rangiffler.network.test;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;
import io.student.rangiffler.network.PatchedOperation;
import io.student.rangiffler.network.test.PlaywrightFakes.Outcome;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static io.student.rangiffler.network.test.PlaywrightFakes.apiResponse;
import static io.student.rangiffler.network.test.PlaywrightFakes.route;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that {@link PatchedOperation} gives the browser the real response with one value replaced and fails with the operation, the path and the reason when it cannot, using a fake route and a fake response.
 */
@DisplayName("PatchedOperation replaces one value of the real response")
class PatchedOperationTest {

    private static final String REAL = "{\"data\":{\"items\":[{\"name\":\"a\",\"total\":2},{\"name\":\"b\",\"total\":5}]}}";
    private static final String BODY = "{\"operationName\":\"GetItems\"}";

    @Test
    @DisplayName("Replaces the value at the path and keeps the rest of the response")
    void shouldReplaceValueAndKeepRest() {
        List<Outcome> outcomes = new ArrayList<>();
        new PatchedOperation("GetItems", "$.data.items[?(@.name == 'b')].total", 77).accept(route(BODY, apiResponse(REAL), outcomes, options -> {
        }));
        JsonMapper mapper = JsonMapper.builder().build();
        assertEquals(
                mapper.readTree("{\"data\":{\"items\":[{\"name\":\"a\",\"total\":2},{\"name\":\"b\",\"total\":77}]}}"),
                mapper.readTree(outcomes.getFirst().body()),
                "The value at the path was not replaced or the rest of the response changed"
        );
    }

    @Test
    @DisplayName("Answers with the real response, so its status and headers stay the real ones")
    void shouldAnswerWithRealResponse() {
        APIResponse fetched = apiResponse(REAL);
        AtomicReference<Route.FulfillOptions> answered = new AtomicReference<>();
        new PatchedOperation("GetItems", "$.data.items[0].total", 1).accept(route(BODY, fetched, new ArrayList<>(), answered::set));
        assertSame(fetched, answered.get().response, "The answer was not built on the real response, so its status and headers were lost");
    }

    @Test
    @DisplayName("Names the operation, the path and the reason when the path finds no value")
    void shouldNameOperationPathAndReasonWhenPathFindsNothing() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.nothing: the path finds no value in the response",
                failure("$.data.nothing", REAL).getMessage(),
                "The failure did not name the operation, the path and that the path finds no value"
        );
    }

    @Test
    @DisplayName("Names the operation, the path and the reason when the response is not JSON")
    void shouldNameOperationPathAndReasonWhenResponseIsNotJson() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.items: the response is not JSON",
                failure("$.data.items", "<html>oops").getMessage(),
                "The failure did not name the operation, the path and that the response is not JSON"
        );
    }

    @Test
    @DisplayName("Names the reason when a JSON response is followed by other text")
    void shouldNameReasonWhenJsonIsFollowedByText() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.items: the response is not JSON",
                failure("$.data.items", REAL + " junk").getMessage(),
                "A response with text after the JSON was taken for a valid one"
        );
    }

    @Test
    @DisplayName("Names the reason when the response is empty")
    void shouldNameReasonWhenResponseIsEmpty() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.items: the response is empty",
                failure("$.data.items", "").getMessage(),
                "An empty response was not named as empty"
        );
    }

    @Test
    @DisplayName("Names the operation and the path when the real response cannot be fetched")
    void shouldNameOperationAndPathWhenFetchFails() {
        String message = assertThrows(
                IllegalStateException.class,
                () -> new PatchedOperation("GetItems", "$.data.items", 1).accept(route(BODY, new ArrayList<>()))
        ).getMessage();
        assertTrue(
                message.startsWith("The operation GetItems cannot patch the value at the path $.data.items: "),
                "The failure of the fetch did not name the operation and the path: " + message
        );
    }

    @Test
    @DisplayName("Keeps the failure of the answer as the cause")
    void shouldKeepFailureOfAnswerAsCause() {
        assertEquals(
                IllegalArgumentException.class,
                assertThrows(
                        IllegalStateException.class,
                        () -> new PatchedOperation("GetItems", "$.data.items[0].total", 1).accept(route(BODY, apiResponse(REAL), new ArrayList<>(), options -> {
                            throw new IllegalArgumentException("The answer cannot be sent");
                        }))
                ).getCause().getClass(),
                "The failure of the answer was lost"
        );
    }

    @Test
    @DisplayName("Names the type of the failure when it has no message")
    void shouldNameTypeWhenFailureHasNoMessage() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.items[0].total: IllegalArgumentException",
                assertThrows(
                        IllegalStateException.class,
                        () -> new PatchedOperation("GetItems", "$.data.items[0].total", 1).accept(route(BODY, apiResponse(REAL), new ArrayList<>(), options -> {
                            throw new IllegalArgumentException();
                        }))
                ).getMessage(),
                "A failure without a message was named null"
        );
    }

    @Test
    @DisplayName("Passes on an Error as it is and adds the operation and the path to it")
    void shouldAddOperationAndPathToError() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.items[0].total",
                assertThrows(
                        AssertionError.class,
                        () -> new PatchedOperation("GetItems", "$.data.items[0].total", 1).accept(route(BODY, apiResponse(REAL), new ArrayList<>(), options -> {
                            throw new AssertionError("The answer failed");
                        }))
                ).getSuppressed()[0].getMessage(),
                "The Error did not carry the operation and the path"
        );
    }

    @Test
    @DisplayName("Leaves the abort of the request to GqlStubs, so it does not touch the route when it fails")
    void shouldNotTouchRouteWhenItFails() {
        List<Outcome> outcomes = new ArrayList<>();
        assertThrows(
                IllegalStateException.class,
                () -> new PatchedOperation("GetItems", "$.data.nothing", 1).accept(route(BODY, apiResponse(REAL), outcomes, options -> {
                }))
        );
        assertEquals(List.of(), outcomes, "The operation answered or aborted the request itself instead of leaving it to GqlStubs");
    }

    private static IllegalStateException failure(String path, String response) {
        return assertThrows(
                IllegalStateException.class,
                () -> new PatchedOperation("GetItems", path, 1).accept(route(BODY, apiResponse(response), new ArrayList<>(), options -> {
                }))
        );
    }
}
