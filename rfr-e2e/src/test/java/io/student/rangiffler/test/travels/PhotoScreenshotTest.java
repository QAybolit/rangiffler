package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.MockPhoto;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("Travels")
@Feature("Photo screenshots")
@UiTest
class PhotoScreenshotTest extends BaseTravelsTest {

    @Test
    @DisplayName("Photo card looks as its baseline")
    void shouldLookAsBaselineForPhotoCard(@User TestUser user) {
        openFeed(user)
                .shouldHavePhotoCount(4)
                .photo(MockPhoto.PARIS.description())
                .checkThatScreenshot("photo-card-paris");
    }

    @Test
    @DisplayName("List of photo cards looks as its baseline")
    void shouldLookAsBaselineForPhotoList(@User TestUser user) {
        openFeed(user)
                .shouldHavePhotoCount(4)
                .checkThatPhotosScreenshot("photo-list-own");
    }
}
