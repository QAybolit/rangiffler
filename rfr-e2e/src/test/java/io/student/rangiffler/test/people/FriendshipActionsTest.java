package io.student.rangiffler.test.people;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.GuestSession;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.UserSession;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.component.Notification;
import io.student.rangiffler.ui.component.PeopleButton;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("People")
@Feature("Friendship")
@UiTest
class FriendshipActionsTest extends BasePeopleTest {

    @Test
    @DisplayName("Friend request sent by one user shows up as an income invitation of the other")
    void shouldSendFriendRequest(@User TestUser sender, @Session @User UserSession receiver) {
        String invited = receiver.user().username();
        openPeople(sender)
                .openAllPeople()
                .search(invited)
                .clickAdd(invited)
                .shouldHaveNotification(Notification.INVITATION_SENT)
                .shouldHaveInvitationSent(invited)
                .openOutcomeInvitations()
                .shouldHaveUsers(invited);
        new MyTravelsPage(receiver.page())
                .sidebar()
                .openPeople()
                .openIncomeInvitations()
                .shouldHaveUsers(sender.username())
                .shouldHaveButtons(sender.username(), PeopleButton.ACCEPT, PeopleButton.DECLINE)
                .shouldNotHaveButtons(sender.username(), PeopleButton.ADD, PeopleButton.REMOVE);
    }

    @Test
    @DisplayName("Accepted friend request makes both users friends")
    void shouldAcceptFriendRequest(@User(incomeInvitations = 1) TestUser receiver, @Session GuestSession inviterSession) {
        TestUser inviter = receiver.incomeInvitations().getFirst();
        openPeople(receiver)
                .openIncomeInvitations()
                .clickAccept(inviter.username())
                .shouldHaveNotification(Notification.INVITATION_ACCEPTED)
                .shouldNotHaveUsers(inviter.username())
                .openFriends()
                .shouldHaveUsers(inviter.username())
                .shouldHaveButtons(inviter.username(), PeopleButton.REMOVE)
                .shouldNotHaveButtons(inviter.username(), PeopleButton.ADD, PeopleButton.ACCEPT, PeopleButton.DECLINE);
        openPeople(inviterSession.page(), inviter)
                .openFriends()
                .shouldHaveUsers(receiver.username())
                .shouldHaveButtons(receiver.username(), PeopleButton.REMOVE)
                .shouldNotHaveButtons(receiver.username(), PeopleButton.ADD, PeopleButton.ACCEPT, PeopleButton.DECLINE);
    }

    @Test
    @DisplayName("Declined friend request leaves both users able to invite each other again")
    void shouldDeclineFriendRequest(@User(incomeInvitations = 1) TestUser receiver, @Session GuestSession inviterSession) {
        TestUser inviter = receiver.incomeInvitations().getFirst();
        openPeople(receiver)
                .openIncomeInvitations()
                .clickDecline(inviter.username())
                .shouldHaveNotification(Notification.INVITATION_DECLINED)
                .shouldNotHaveUsers(inviter.username())
                .openAllPeople()
                .search(inviter.username())
                .shouldHaveButtons(inviter.username(), PeopleButton.ADD)
                .shouldNotHaveButtons(inviter.username(), PeopleButton.ACCEPT, PeopleButton.DECLINE, PeopleButton.REMOVE);
        openPeople(inviterSession.page(), inviter)
                .openAllPeople()
                .search(receiver.username())
                .shouldHaveButtons(receiver.username(), PeopleButton.ADD)
                .shouldNotHaveButtons(receiver.username(), PeopleButton.CANCEL, PeopleButton.REMOVE);
    }

    @Test
    @DisplayName("Cancelled outgoing friend request disappears from the invitations of the invited user")
    void shouldCancelOutgoingFriendRequest(@Session @User(outcomeInvitations = 1) UserSession alice) {
        TestUser invited = alice.user().outcomeInvitations().getFirst();
        new MyTravelsPage(alice.page())
                .sidebar()
                .openPeople()
                .openOutcomeInvitations()
                .clickCancel(invited.username())
                .shouldHaveNotification(Notification.INVITATION_CANCELLED)
                .shouldNotHaveUsers(invited.username());
        openPeople(invited)
                .openIncomeInvitations()
                .reload()
                .shouldBeEmpty()
                .openAllPeople()
                .search(alice.user().username())
                .shouldHaveButtons(alice.user().username(), PeopleButton.ADD)
                .shouldNotHaveButtons(alice.user().username(), PeopleButton.ACCEPT, PeopleButton.DECLINE);
    }

    @Test
    @DisplayName("Friend removed by the user is shown to the friend as a stranger who can be invited")
    void shouldRemoveFriendWhenInitiatorRemoves(@User(friends = 1) TestUser user, @Session GuestSession friendSession) {
        TestUser friend = user.friends().getFirst();
        openPeople(user)
                .openFriends()
                .clickRemove(friend.username())
                .shouldHaveNotification(Notification.FRIEND_DELETED)
                .openAllPeople()
                .search(friend.username())
                .shouldHaveButtons(friend.username(), PeopleButton.ADD)
                .shouldNotHaveButtons(friend.username(), PeopleButton.REMOVE);
        openPeople(friendSession.page(), friend)
                .openAllPeople()
                .search(user.username())
                .shouldHaveButtons(user.username(), PeopleButton.ADD)
                .shouldNotHaveButtons(user.username(), PeopleButton.REMOVE);
    }

    @Test
    @DisplayName("User removed by the friend is shown to the user as a stranger who can be invited")
    void shouldRemoveFriendWhenFriendRemoves(@User(friends = 1) TestUser user, @Session GuestSession friendSession) {
        TestUser friend = user.friends().getFirst();
        openPeople(friendSession.page(), friend)
                .openFriends()
                .clickRemove(user.username())
                .shouldHaveNotification(Notification.FRIEND_DELETED)
                .openAllPeople()
                .search(user.username())
                .shouldHaveButtons(user.username(), PeopleButton.ADD)
                .shouldNotHaveButtons(user.username(), PeopleButton.REMOVE);
        openPeople(user)
                .openAllPeople()
                .search(friend.username())
                .shouldHaveButtons(friend.username(), PeopleButton.ADD)
                .shouldNotHaveButtons(friend.username(), PeopleButton.REMOVE);
    }
}
