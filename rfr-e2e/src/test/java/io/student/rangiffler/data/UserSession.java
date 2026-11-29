package io.student.rangiffler.data;

import com.microsoft.playwright.Page;
import io.student.rangiffler.network.GqlStubs;

import java.util.Optional;

/**
 * A page of its own browser context where the test user is already signed in, with the stubs of that context when the session asked for them.
 */
public record UserSession(Page page, TestUser user, Optional<GqlStubs> stubs) {
}
