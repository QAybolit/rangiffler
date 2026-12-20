package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.test.BaseWebTest;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.ui.page.WelcomePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("Travels")
@Feature("Add photo dialog")
@UiTest
class AddPhotoDialogTest extends BaseWebTest {

    @Test
    @DisplayName("Saving without an image announces the upload error")
    void saveWithoutImageAnnouncesUploadError(@User TestUser user) {
        openFeed(user)
                .shouldHavePhotoCount(4)
                .clickAddPhoto()
                .clickSave()
                .checkThatMissingImageAriaSnapshot("Russian Federation");
    }

    private MyTravelsPage openFeed(TestUser user) {
        return new WelcomePage(page)
                .open()
                .clickLogin()
                .login(user.username(), user.password());
    }
}
