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
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("Travels")
@Feature("Photo screenshots")
@UiTest
class PhotoScreenshotTest extends BaseWebTest {

    @Test
    @DisplayName("Photo card looks as its baseline")
    void shouldLookAsBaselineForPhotoCard(@User TestUser user) {
        MyTravelsPage feed = openFeed(user).shouldHavePhotoCount(4);
        new ScreenshotAssertions(BaselineStore.current())
                .assertMatches("photo-card-paris", feed.photo(MockPhoto.PARIS.description()).screenshot());
    }

    @Test
    @DisplayName("List of photo cards looks as its baseline")
    void shouldLookAsBaselineForPhotoList(@User TestUser user) {
        MyTravelsPage feed = openFeed(user).shouldHavePhotoCount(4);
        new ScreenshotAssertions(BaselineStore.current())
                .assertMatches("photo-list-own", feed.photosScreenshot());
    }

    private MyTravelsPage openFeed(TestUser user) {
        return new WelcomePage(page)
                .open()
                .clickLogin()
                .login(user.username(), user.password());
    }
}
