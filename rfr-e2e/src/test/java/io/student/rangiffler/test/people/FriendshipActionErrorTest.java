package io.student.rangiffler.test.people;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlErrorType;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

@Epic("People")
@Feature("Friendship errors")
@UiTest
class FriendshipActionErrorTest extends BasePeopleTest {

    @Test
    @DisplayName("A BAD_REQUEST error of the server shows its text and leaves the person without an invitation")
    void badRequestShowsServerText(GqlStubs stubs, @User TestUser erin, @User TestUser frank) {
        String text = "Invitation to " + frank.username() + " refused " + UUID.randomUUID();
        stubs.error("FriendshipAction", GqlErrorType.BAD_REQUEST, text);
        openPeople(erin)
                .openAllPeople()
                .search(frank.username())
                .clickAdd(frank.username())
                .shouldHaveNotification(text)
                .shouldHaveStatus(frank.username(), FriendStatus.NOT_FRIEND);
    }

    @Test
    @DisplayName("An INTERNAL_ERROR of the server shows the general text of the frontend instead of the text of the server")
    void internalErrorShowsFrontText(GqlStubs stubs, @User TestUser grace, @User TestUser heidi) {
        stubs.error("FriendshipAction", GqlErrorType.INTERNAL_ERROR, "Internal failure " + UUID.randomUUID());
        openPeople(grace)
                .openAllPeople()
                .search(heidi.username())
                .clickAdd(heidi.username())
                .shouldHaveNotification(Notification.INVITATION_NOT_SENT.text())
                .shouldHaveStatus(heidi.username(), FriendStatus.NOT_FRIEND);
    }
}
