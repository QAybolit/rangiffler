package io.student.rangiffler.data.fixture;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks that {@link BrowserSessionFixture} removes the stubs of its context before it closes the context, using a fake browser context that records the calls.
 */
@DisplayName("BrowserSessionFixture owns an additional browser context and its stubs")
class BrowserSessionFixtureTest {

    @Test
    @DisplayName("Removes from the context the handler its stubs registered")
    void shouldRemoveHandlerOfStubs() {
        List<List<Object>> calls = new ArrayList<>();
        BrowserSessionFixture fixture = opened(context(calls, () -> {
        }));
        fixture.stubs();
        fixture.close();
        assertEquals(arguments(calls, "route"), arguments(calls, "unroute"), "The handler of the stubs was not removed from the context");
    }

    @Test
    @DisplayName("Removes the stubs before it closes the context")
    void shouldRemoveStubsBeforeClosingContext() {
        List<List<Object>> calls = new ArrayList<>();
        BrowserSessionFixture fixture = opened(context(calls, () -> {
        }));
        fixture.stubs();
        fixture.close();
        assertEquals(List.of("newPage", "route", "unroute", "close"), names(calls), "The stubs were not removed before the context was closed");
    }

    @Test
    @DisplayName("Closes the context when its stubs cannot be removed")
    void shouldCloseContextWhenStubsCannotBeRemoved() {
        List<List<Object>> calls = new ArrayList<>();
        BrowserSessionFixture fixture = opened(context(calls, () -> {
            throw new IllegalStateException("The route cannot be removed");
        }));
        fixture.stubs();
        assertEquals(
                List.of("The route cannot be removed", "close"),
                List.of(assertThrows(IllegalStateException.class, fixture::close).getMessage(), names(calls).getLast()),
                "The context was left open or the failure of the removal was lost"
        );
    }

    @Test
    @DisplayName("Watches the context only once however often the stubs are asked for")
    void shouldCreateStubsOnce() {
        List<List<Object>> calls = new ArrayList<>();
        BrowserSessionFixture fixture = opened(context(calls, () -> {
        }));
        fixture.stubs();
        fixture.stubs();
        assertEquals(List.of("newPage", "route"), names(calls), "The context was watched more than once");
    }

    @Test
    @DisplayName("Only closes the context when nobody asked for the stubs")
    void shouldOnlyCloseContextWithoutStubs() {
        List<List<Object>> calls = new ArrayList<>();
        opened(context(calls, () -> {
        })).close();
        assertEquals(List.of("newPage", "close"), names(calls), "A context without stubs was not simply closed");
    }

    private static BrowserSessionFixture opened(BrowserContext context) {
        BrowserSessionFixture fixture = new BrowserSessionFixture(() -> context);
        fixture.create();
        return fixture;
    }

    private static List<Object> names(List<List<Object>> calls) {
        return calls.stream().map(List::getFirst).toList();
    }

    private static List<List<Object>> arguments(List<List<Object>> calls, String name) {
        return calls.stream()
                .filter(call -> call.getFirst().equals(name))
                .map(call -> call.subList(1, 3))
                .toList();
    }

    private static List<Object> call(String name, Object[] args) {
        List<Object> call = new ArrayList<>(List.of(name));
        if (args != null) {
            call.addAll(Arrays.asList(args));
        }
        return call;
    }

    private static BrowserContext context(List<List<Object>> calls, Runnable onUnroute) {
        Page page = (Page) Proxy.newProxyInstance(
                Page.class.getClassLoader(),
                new Class<?>[]{Page.class},
                (proxy, method, args) -> {
                    throw new UnsupportedOperationException(method.getName());
                }
        );
        return (BrowserContext) Proxy.newProxyInstance(
                BrowserContext.class.getClassLoader(),
                new Class<?>[]{BrowserContext.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "pages" -> List.of();
                    case "newPage" -> {
                        calls.add(List.of(method.getName()));
                        yield page;
                    }
                    case "route", "close" -> {
                        calls.add(call(method.getName(), args));
                        yield null;
                    }
                    case "unroute" -> {
                        calls.add(call(method.getName(), args));
                        onUnroute.run();
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
