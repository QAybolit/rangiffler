package io.student.rangiffler.test.people;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.UserSession;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotSame;

@Epic("People")
@Feature("GraphQL stubs isolation")
@UiTest
class GqlStubsIsolationTest extends BasePeopleTest {

    private static final String STUB_FRIEND = "gql_stub_friend";
    private static final String STUB_RESPONSE = "gql/get-friends-with-stub-friend.json";
    private static final String SECOND_STUB_FRIEND = "gql_second_stub_friend";
    private static final String SECOND_STUB_RESPONSE = "gql/get-friends-with-second-stub-friend.json";

    @Test
    @DisplayName("A stub of a session shows its friend only in that session")
    void sessionStubStaysInSession(@User(friends = 1) TestUser alice, @Session(useStubs = true) @User(friends = 1) UserSession bob) {
        assertNotSame(page.context(), bob.page().context(), "The session shares the browser context of the test, so its stub would answer the main page too");
        bob.stubs().orElseThrow().shouldReturnBody("GetFriends", STUB_RESPONSE);
        new MyTravelsPage(bob.page())
                .sidebar()
                .openPeople()
                .openFriends()
                .shouldHaveUsers(STUB_FRIEND);
        openPeople(alice)
                .openFriends()
                .shouldHaveUsers(alice.friends().getFirst().username());
    }

    @Test
    @DisplayName("A stub of the main context shows its friend only in the main context")
    void mainStubStaysInMainContext(GqlStubs stubs, @User(friends = 1) TestUser alice, @Session(useStubs = true) @User(friends = 1) UserSession bob) {
        stubs.shouldReturnBody("GetFriends", STUB_RESPONSE);
        new MyTravelsPage(bob.page())
                .sidebar()
                .openPeople()
                .openFriends()
                .shouldHaveUsers(bob.user().friends().getFirst().username());
        openPeople(alice)
                .openFriends()
                .shouldHaveUsers(STUB_FRIEND);
    }

    @Test
    @DisplayName("Each context shows only the friend of its own stub when both stub the same operation")
    void eachContextShowsOwnStub(GqlStubs stubs, @User(friends = 1) TestUser alice, @Session(useStubs = true) @User(friends = 1) UserSession bob) {
        stubs.shouldReturnBody("GetFriends", STUB_RESPONSE);
        bob.stubs().orElseThrow().shouldReturnBody("GetFriends", SECOND_STUB_RESPONSE);
        openPeople(alice)
                .openFriends()
                .shouldHaveUsers(STUB_FRIEND);
        new MyTravelsPage(bob.page())
                .sidebar()
                .openPeople()
                .openFriends()
                .shouldHaveUsers(SECOND_STUB_FRIEND);
    }
}
