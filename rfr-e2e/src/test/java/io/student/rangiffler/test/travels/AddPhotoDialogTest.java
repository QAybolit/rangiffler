package io.student.rangiffler.test.travels;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Epic("Travels")
@Feature("Add photo dialog")
@UiTest
class AddPhotoDialogTest extends BaseTravelsTest {

    @Test
    @DisplayName("Saving without an image announces the upload error")
    void saveWithoutImageAnnouncesUploadError(@User TestUser user) {
        openFeed(user)
                .shouldBeLoaded()
                .clickAddPhoto()
                .clickSave()
                .checkThatMissingImageAriaSnapshot("Russian Federation");
    }
}
