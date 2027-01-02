package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("Travels")
@Feature("Photo deletion")
@UiTest
class PhotoDeletionTest extends BaseTravelsTest {

    @Test
    @DisplayName("Deleted photo is gone from the feed after a reload")
    void shouldDeletePhoto(@User TestUser user) {
        MyTravelsPage feed = openFeed(user).shouldHavePhotoCount(4);
        feed.photo("Амстердам!").clickDelete();
        feed.shouldHaveNotification(Notification.PHOTO_DELETED);
        new AwaitedGqlOperation(page, "GetFeed", feed::reload).await();
        feed.shouldNotHavePhotos("Амстердам!").shouldHavePhotoCount(3);
    }
}
