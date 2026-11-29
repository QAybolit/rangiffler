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

/**
 * Checks that {@link PatchedOperation} gives the browser the real response with one value replaced and refuses a path that finds nothing, using a fake route and a fake response.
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
    @DisplayName("Aborts the request when the path finds no value")
    void shouldAbortRequestWhenPathFindsNothing() {
        List<Outcome> outcomes = new ArrayList<>();
        assertThrows(
                IllegalStateException.class,
                () -> new PatchedOperation("GetItems", "$.data.nothing", 1).accept(route(BODY, apiResponse(REAL), outcomes, options -> {
                }))
        );
        assertEquals(List.of(Outcome.aborted()), outcomes, "The request was not aborted when the path found no value");
    }

    @Test
    @DisplayName("Aborts the request when the response is not JSON")
    void shouldAbortRequestWhenResponseIsNotJson() {
        List<Outcome> outcomes = new ArrayList<>();
        assertThrows(
                IllegalStateException.class,
                () -> new PatchedOperation("GetItems", "$.data.items", 1).accept(route(BODY, apiResponse("<html>oops"), outcomes, options -> {
                }))
        );
        assertEquals(List.of(Outcome.aborted()), outcomes, "The request was left waiting when the response was not JSON");
    }

    @Test
    @DisplayName("Aborts the request and passes on the failure when the real response cannot be fetched")
    void shouldAbortRequestWhenFetchFails() {
        List<Outcome> outcomes = new ArrayList<>();
        assertThrows(IllegalStateException.class, () -> new PatchedOperation("GetItems", "$.data.items", 1).accept(route(BODY, outcomes)));
        assertEquals(List.of(Outcome.aborted()), outcomes, "The request was left waiting when the real response could not be fetched");
    }

    @Test
    @DisplayName("Aborts the request when the answer cannot be sent")
    void shouldAbortRequestWhenFulfillFails() {
        List<Outcome> outcomes = new ArrayList<>();
        assertThrows(
                IllegalStateException.class,
                () -> new PatchedOperation("GetItems", "$.data.items[0].total", 1).accept(route(BODY, apiResponse(REAL), outcomes, options -> {
                    throw new IllegalArgumentException("The answer cannot be sent");
                }))
        );
        assertEquals(
                List.of("fulfill", "abort"),
                outcomes.stream().map(Outcome::kind).toList(),
                "The request was not aborted after the answer failed"
        );
    }

    @Test
    @DisplayName("Keeps the first failure and adds the failure of the abort as suppressed")
    void shouldKeepFirstFailureWhenAbortFails() {
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> new PatchedOperation("GetItems", "$.data.items", 1).accept(route(BODY, options -> {
                }))
        );
        assertEquals(
                List.of(UnsupportedOperationException.class, IllegalStateException.class),
                List.of(thrown.getCause().getClass(), thrown.getSuppressed()[0].getClass()),
                "The failure of the abort replaced the first failure or was lost"
        );
    }

    @Test
    @DisplayName("Aborts the request and passes on the Error when the answer fails with an Error")
    void shouldAbortRequestWhenErrorIsThrown() {
        List<Outcome> outcomes = new ArrayList<>();
        assertThrows(
                AssertionError.class,
                () -> new PatchedOperation("GetItems", "$.data.items[0].total", 1).accept(route(BODY, apiResponse(REAL), outcomes, options -> {
                    throw new AssertionError("The answer failed");
                }))
        );
        assertEquals(
                List.of("fulfill", "abort"),
                outcomes.stream().map(Outcome::kind).toList(),
                "The request was left waiting when the answer failed with an Error"
        );
    }

    @Test
    @DisplayName("Names the operation, the path and the reason when the path finds no value")
    void shouldNameOperationPathAndReasonWhenPathFindsNothing() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.nothing: the path finds no value in the response",
                assertThrows(
                        IllegalStateException.class,
                        () -> new PatchedOperation("GetItems", "$.data.nothing", 1).accept(route(BODY, apiResponse(REAL), new ArrayList<>(), options -> {
                        }))
                ).getMessage(),
                "The failure did not name the operation, the path and that the path finds no value"
        );
    }

    @Test
    @DisplayName("Names the operation, the path and the reason when the response is not JSON")
    void shouldNameOperationPathAndReasonWhenResponseIsNotJson() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.items: the response is not JSON",
                assertThrows(
                        IllegalStateException.class,
                        () -> new PatchedOperation("GetItems", "$.data.items", 1).accept(route(BODY, apiResponse("<html>oops"), new ArrayList<>(), options -> {
                        }))
                ).getMessage(),
                "The failure did not name the operation, the path and that the response is not JSON"
        );
    }

    @Test
    @DisplayName("Names the operation, the path and the reason when the real response cannot be fetched")
    void shouldNameOperationPathAndReasonWhenFetchFails() {
        assertEquals(
                "The operation GetItems cannot patch the value at the path $.data.items: fetch",
                assertThrows(
                        IllegalStateException.class,
                        () -> new PatchedOperation("GetItems", "$.data.items", 1).accept(route(BODY, new ArrayList<>()))
                ).getMessage(),
                "The failure did not name the operation, the path and the reason of the failed fetch"
        );
    }
}
