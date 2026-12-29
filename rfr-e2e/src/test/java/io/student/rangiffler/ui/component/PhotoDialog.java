package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.Notification;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class PhotoDialog {

    private final Locator dialog;
    private final Locator saveButton;

    public PhotoDialog(Page page) {
        this.dialog = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Add photo").setExact(true));
        this.saveButton = dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Save").setExact(true));
    }

    @Step("Click 'Save' in the 'Add photo' dialog")
    public PhotoDialog clickSave() {
        saveButton.click();
        return this;
    }

    @Step("Check the aria snapshot of the 'Add photo' dialog without an image, with the country {country}")
    public PhotoDialog checkThatMissingImageAriaSnapshot(String country) {
        assertThat(dialog).matchesAriaSnapshot("""
                - dialog "Add photo":
                  - /children: deep-equal
                  - heading "Add photo" [level=2]
                  - button "Upload new image"
                  - alert: %s
                  - text: Country
                  - combobox "Country":
                    - img "%s"
                    - text: %s
                  - text: Description
                  - textbox "Description":
                    - /placeholder: About this photo
                  - button "Save"
                  - button "Close"
                """.formatted(Notification.IMAGE_NOT_UPLOADED.text(), country, country));
        return this;
    }
}
