package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.MockPhoto;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.test.BaseWebTest;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.ui.page.WelcomePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("Travels")
@Feature("Photo card aria snapshot")
@UiTest
class PhotoCardAriaSnapshotTest extends BaseWebTest {

    @Test
    @DisplayName("Own photo card matches its aria snapshot")
    void shouldMatchSnapshotOfOwnPhoto(@User TestUser user) {
        MockPhoto photo = MockPhoto.PARIS;
        openFeed(user)
                .photo(photo.description())
                .checkThatAriaSnapshot(photo.country(), photo.description(), photo.likes(), false, true);
    }

    @Test
    @DisplayName("Photo card of a friend with one like matches its aria snapshot")
    void shouldMatchSnapshotOfFriendPhoto(@User TestUser user) {
        MockPhoto photo = MockPhoto.THAILAND;
        openFeed(user)
                .showWithFriends()
                .photo(photo.description())
                .checkThatAriaSnapshot(photo.country(), photo.description(), photo.likes(), false, false);
    }

    @Test
    @DisplayName("Liked photo card matches its aria snapshot")
    void shouldMatchSnapshotOfLikedPhoto(@User TestUser user) {
        MockPhoto photo = MockPhoto.NEW_YORK;
        openFeed(user)
                .photo(photo.description())
                .clickLike()
                .checkThatAriaSnapshot(photo.country(), photo.description(), photo.likes() + 1, true, true);
    }

    private MyTravelsPage openFeed(TestUser user) {
        return new WelcomePage(page)
                .open()
                .clickLogin()
                .login(user.username(), user.password());
    }
}
