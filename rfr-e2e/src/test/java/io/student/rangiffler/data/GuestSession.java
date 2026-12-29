package io.student.rangiffler.data;

import com.microsoft.playwright.Page;
import io.student.rangiffler.network.GqlStubs;

import java.util.Optional;

/**
 * A page of its own browser context where nobody is signed in, with the stubs of that context when the session asked for them.
 */
public record GuestSession(Page page, Optional<GqlStubs> stubs) {
}
