package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.test.BaseWebTest;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.ui.page.WelcomePage;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("Travels")
@Feature("Photo deletion")
@UiTest
class PhotoDeletionTest extends BaseWebTest {

    @Test
    @Disabled("The backend keeps photos in mocks, so a deleted photo comes back after a reload")
    @DisplayName("Deleted photo is gone from the feed after a reload")
    void shouldDeletePhoto(@User TestUser user, GqlStubs stubs) {
        MyTravelsPage feed = openFeed(user).shouldHavePhotoCount(4);
        feed.photo("Амстердам!").clickDelete();
        feed.shouldHaveNotification(Notification.PHOTO_DELETED);
        stubs.shouldReturnBody("GetFeed", "gql/GetFeedWithoutAmsterdam.json");
        new AwaitedGqlOperation(page, "GetFeed", feed::reload).await();
        feed.shouldHavePhotoCount(3).shouldNotHavePhotos("Амстердам!");
    }

    private MyTravelsPage openFeed(TestUser user) {
        return new WelcomePage(page)
                .open()
                .clickLogin()
                .login(user.username(), user.password());
    }
}
