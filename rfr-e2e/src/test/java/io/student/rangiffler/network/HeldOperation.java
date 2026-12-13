package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import io.qameta.allure.Step;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A GraphQL operation whose requests wait in the browser until the test lets them go to the backend, so a test can look at the page while the data is still on its way.
 */
public final class HeldOperation implements GqlOperation {

    private final String name;
    private final List<Route> parked;
    private final AtomicBoolean released;

    HeldOperation(String name) {
        this.name = name;
        this.parked = new CopyOnWriteArrayList<>();
        this.released = new AtomicBoolean();
    }

    @Override
    public String name() {
        return name;
    }

    /**
     * Keeps the request until the release, and sends it to the backend at once when the operation is released already. The release is checked after the request is parked, so a release that comes in between cannot leave it there, and the removal from the list makes sure a request goes on exactly once.
     */
    @Override
    public void accept(Route route) {
        parked.add(route);
        if (released.get() && parked.remove(route)) {
            route.fallback();
        }
    }

    /**
     * Sends the waiting requests to the backend and lets the later ones go there at once; calling it again does nothing.
     */
    @Step("Release the held operation")
    public void release() {
        if (released.compareAndSet(false, true)) {
            List.copyOf(parked).stream().filter(parked::remove).forEach(Route::fallback);
        }
    }
}
