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
@Feature("People aria snapshot")
@UiTest
class PeopleAriaSnapshotTest extends BasePeopleTest {

    @Test
    @DisplayName("The table row of a friend matches its aria snapshot")
    void shouldMatchSnapshotOfFriendRow(@User(friends = 1) TestUser user) {
        String username = user.friends().getFirst().username();
        PeoplePage people = openPeople(user);
        people.openFriends()
                .checkThatTabsAriaSnapshot(username, "---", "---", "Russian Federation", FriendStatus.FRIEND);
    }

    @Test
    @DisplayName("The table row of an inviter matches its aria snapshot")
    void shouldMatchSnapshotOfInviterRow(@User(incomeInvitations = 1) TestUser user) {
        String username = user.incomeInvitations().getFirst().username();
        PeoplePage people = openPeople(user);
        people.openIncomeInvitations()
                .checkThatTabsAriaSnapshot(username, "---", "---", "Russian Federation", FriendStatus.INVITATION_RECEIVED);
    }

    @Test
    @DisplayName("The table row of an invited user matches its aria snapshot")
    void shouldMatchSnapshotOfInvitedRow(@User(outcomeInvitations = 1) TestUser user) {
        String username = user.outcomeInvitations().getFirst().username();
        PeoplePage people = openPeople(user);
        people.openOutcomeInvitations()
                .checkThatTabsAriaSnapshot(username, "---", "---", "Russian Federation", FriendStatus.INVITATION_SENT);
    }

    @Test
    @DisplayName("The table row of a stranger matches its aria snapshot")
    void shouldMatchSnapshotOfStrangerRow(@User TestUser user, @User TestUser stranger) {
        PeoplePage people = openPeople(user);
        people.openAllPeople()
                .search(stranger.username())
                .checkThatTabsAriaSnapshot(stranger.username(), "---", "---", "Russian Federation", FriendStatus.NOT_FRIEND);
    }

    @Test
    @DisplayName("The list item of a friend matches its aria snapshot")
    void shouldMatchSnapshotOfFriendListItem(@User(friends = 1) TestUser user) {
        String username = user.friends().getFirst().username();
        PeoplePage people = openPeople(user);
        page.setViewportSize(600, 900);
        people.openFriends()
                .checkThatCompactAriaSnapshot(username, "---", "---", "Russian Federation", FriendStatus.FRIEND, false);
    }

    @Test
    @DisplayName("The list item of an inviter matches its aria snapshot")
    void shouldMatchSnapshotOfInviterListItem(@User(incomeInvitations = 1) TestUser user) {
        String username = user.incomeInvitations().getFirst().username();
        PeoplePage people = openPeople(user);
        page.setViewportSize(600, 900);
        people.openIncomeInvitations()
                .checkThatCompactAriaSnapshot(username, "---", "---", "Russian Federation", FriendStatus.INVITATION_RECEIVED, false);
    }

    @Test
    @DisplayName("The list item of an invited user matches its aria snapshot")
    void shouldMatchSnapshotOfInvitedListItem(@User(outcomeInvitations = 1) TestUser user) {
        String username = user.outcomeInvitations().getFirst().username();
        PeoplePage people = openPeople(user);
        page.setViewportSize(600, 900);
        people.openOutcomeInvitations()
                .checkThatCompactAriaSnapshot(username, "---", "---", "Russian Federation", FriendStatus.INVITATION_SENT, false);
    }

    @Test
    @DisplayName("The list item of a stranger matches its aria snapshot")
    void shouldMatchSnapshotOfStrangerListItem(@User TestUser user, @User TestUser stranger) {
        PeoplePage people = openPeople(user);
        page.setViewportSize(600, 900);
        people.openAllPeople()
                .search(stranger.username())
                .checkThatCompactAriaSnapshot(stranger.username(), "---", "---", "Russian Federation", FriendStatus.NOT_FRIEND, false);
    }
}
