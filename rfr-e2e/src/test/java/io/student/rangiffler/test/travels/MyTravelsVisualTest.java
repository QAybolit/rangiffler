package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.MockPhoto;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.test.BaseWebTest;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.ui.page.WelcomePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UiTest
class MyTravelsVisualTest extends BaseWebTest {

    @Nested
    @Theme(Theme.Mode.LIGHT)
    @DisplayName("Light theme")
    class Light extends Screenshots {

        Light() {
            super(Theme.Mode.LIGHT);
        }
    }

    @Nested
    @Theme(Theme.Mode.DARK)
    @DisplayName("Dark theme")
    class Dark extends Screenshots {

        Dark() {
            super(Theme.Mode.DARK);
        }
    }

    @Epic("Travels")
    @Feature("Photo visual")
    abstract class Screenshots {

        private final Theme.Mode theme;

        Screenshots(Theme.Mode theme) {
            this.theme = theme;
        }

        @Test
        @DisplayName("Photo card looks as its baseline")
        void shouldLookAsBaselineForPhotoCard(@User TestUser user) {
            openFeed(user)
                    .shouldHavePhotoCount(4)
                    .photo(MockPhoto.PARIS.description())
                    .checkThatScreenshot("travels-card-paris-" + theme);
        }

        @Test
        @DisplayName("List of photo cards looks as its baseline")
        void shouldLookAsBaselineForPhotoList(@User TestUser user) {
            openFeed(user)
                    .shouldHavePhotoCount(4)
                    .checkThatPhotosScreenshot("travels-list-own-" + theme);
        }
    }

    private MyTravelsPage openFeed(TestUser user) {
        return new WelcomePage(page)
                .open()
                .clickLogin()
                .login(user.username(), user.password());
    }
}
