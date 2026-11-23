package io.student.rangiffler.network;

import com.microsoft.playwright.Request;
import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks that {@link GqlRequest} reads the operation name and the variables from the JSON body of a request and fails at once on a request that is not a GraphQL operation.
 */
@DisplayName("GqlRequest reads the operation of a GraphQL request")
class GqlRequestTest {

    private static final String API = TestConfig.apiUrl() + "/graphql";

    @Test
    @DisplayName("Tells the name of the operation")
    void shouldTellOperationName() {
        assertEquals(
                "GetPeople",
                new GqlRequest(request(API, "{\"operationName\":\"GetPeople\",\"query\":\"query GetPeople { user { id } }\"}")).operationName(),
                "The name of the operation was not read from the body"
        );
    }

    @Test
    @DisplayName("Recognizes the operation of the given name")
    void shouldRecognizeOperation() {
        assertEquals(
                true,
                new GqlRequest(request(API, "{\"operationName\":\"GetFeed\",\"variables\":{}}")).isOperation("GetFeed"),
                "The operation of the given name was not recognized"
        );
    }

    @Test
    @DisplayName("Does not take another operation for the given one")
    void shouldNotRecognizeAnotherOperation() {
        assertEquals(
                false,
                new GqlRequest(request(API, "{\"operationName\":\"GetFriends\"}")).isOperation("GetFeed"),
                "Another operation was taken for the given one"
        );
    }

    @Test
    @DisplayName("Fails on a request to another host")
    void shouldFailOnForeignHost() {
        assertThrows(
                IllegalStateException.class,
                () -> new GqlRequest(request("http://127.0.0.1:1/graphql", "{\"operationName\":\"GetFeed\"}")),
                "A request to another host did not fail"
        );
    }

    @Test
    @DisplayName("Fails on a request without a body")
    void shouldFailOnRequestWithoutBody() {
        assertThrows(
                IllegalStateException.class,
                () -> new GqlRequest(request(API, null)),
                "A request without a body did not fail"
        );
    }

    @Test
    @DisplayName("Fails on a body that is not JSON")
    void shouldFailOnBodyThatIsNotJson() {
        assertThrows(
                IllegalStateException.class,
                () -> new GqlRequest(request(API, "operationName=GetFeed")),
                "A body that is not JSON did not fail"
        );
    }

    @Test
    @DisplayName("Fails on a JSON body that is not an object")
    void shouldFailOnBodyThatIsNotObject() {
        assertThrows(
                IllegalStateException.class,
                () -> new GqlRequest(request(API, "[1,2]")),
                "A JSON body that is not an object did not fail"
        );
    }

    @Test
    @DisplayName("Fails on an operation without a name")
    void shouldFailOnOperationWithoutName() {
        assertThrows(
                IllegalStateException.class,
                () -> new GqlRequest(request(API, "{\"query\":\"{ user { id } }\"}")),
                "An operation without a name did not fail"
        );
    }

    @Test
    @DisplayName("Gives the variables as a tree")
    void shouldGiveVariablesAsTree() {
        assertEquals(
                "{\"page\":7,\"searchQuery\":\"zoé\"}",
                new GqlRequest(request(API, "{\"operationName\":\"GetPeople\",\"variables\":{\"page\":7,\"searchQuery\":\"zoé\"}}")).variables().toString(),
                "The variables were not given as they stand in the body"
        );
    }

    @Test
    @DisplayName("Gives an empty object when the operation has no variables")
    void shouldGiveEmptyVariablesWhenAbsent() {
        assertEquals(
                "{}",
                new GqlRequest(request(API, "{\"operationName\":\"GetUser\"}")).variables().toString(),
                "An operation without variables did not give an empty object"
        );
    }

    @Test
    @DisplayName("Converts the variables to the given type")
    void shouldConvertVariablesToType() {
        assertEquals(
                new Paging(13, 4),
                new GqlRequest(request(API, "{\"operationName\":\"GetFeed\",\"variables\":{\"page\":13,\"size\":4}}")).variables(Paging.class),
                "The variables were not converted to the given type"
        );
    }

    private static Request request(String url, String body) {
        return (Request) Proxy.newProxyInstance(
                Request.class.getClassLoader(),
                new Class<?>[]{Request.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "url" -> url;
                    case "postData" -> body;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    private record Paging(int page, int size) {
    }
}
