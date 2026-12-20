package io.student.rangiffler.test.people;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("People")
@Feature("Friends tab")
@UiTest
class FriendsTabTest extends BasePeopleTest {

    @Test
    @DisplayName("Friends tab lists the friend and not the user who sent an invitation")
    void shouldListOnlyFriends(@User(friends = 1, incomeInvitations = 1) TestUser user) {
        openPeople(user)
                .openFriends()
                .shouldHaveUsers(user.friends().getFirst().username())
                .shouldNotHaveUsers(user.incomeInvitations().getFirst().username());
    }

    @Test
    @DisplayName("Friend row offers the Remove button")
    void shouldOfferRemoveForFriend(@User(friends = 1, incomeInvitations = 1) TestUser user) {
        openPeople(user)
                .openFriends()
                .shouldHaveStatus(user.friends().getFirst().username(), FriendStatus.FRIEND);
    }

    @Test
    @DisplayName("Friends tab is empty when the user has only an invitation")
    void shouldBeEmptyWithoutFriends(@User(incomeInvitations = 1) TestUser user) {
        openPeople(user)
                .openFriends()
                .reload()
                .shouldBeEmpty()
                .openIncomeInvitations()
                .shouldHaveUsers(user.incomeInvitations().getFirst().username());
    }

    @Test
    @DisplayName("Aria snapshot of empty friends tab")
    void tabsNameOpenPanel(@User TestUser user) {
        PeoplePage people = openPeople(user);
        people.openFriends()
                .checkThatTabsAriaSnapshot("Friends");
    }
}
