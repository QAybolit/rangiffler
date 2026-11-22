package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.PeopleButton;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class PeopleRow {

    private final Locator root;

    public PeopleRow(Locator root) {
        this.root = root;
    }

    @Step("Click 'Add'")
    public PeopleRow clickAdd() {
        button(PeopleButton.ADD).click();
        assertThat(waiting()).isVisible();
        return this;
    }

    @Step("Click 'Accept'")
    public PeopleRow clickAccept() {
        button(PeopleButton.ACCEPT).click();
        assertThat(button(PeopleButton.ACCEPT)).hasCount(0);
        return this;
    }

    @Step("Click 'Decline'")
    public PeopleRow clickDecline() {
        button(PeopleButton.DECLINE).click();
        assertThat(button(PeopleButton.DECLINE)).hasCount(0);
        return this;
    }

    @Step("Click 'Cancel'")
    public PeopleRow clickCancel() {
        button(PeopleButton.CANCEL).click();
        assertThat(button(PeopleButton.CANCEL)).hasCount(0);
        return this;
    }

    @Step("Click 'Remove'")
    public PeopleRow clickRemove() {
        button(PeopleButton.REMOVE).click();
        assertThat(button(PeopleButton.REMOVE)).hasCount(0);
        return this;
    }

    @Step("Check that the row has the status {status}")
    public PeopleRow shouldHaveStatus(FriendStatus status) {
        for (PeopleButton button : status.buttons()) {
            assertThat(button(button)).isVisible();
        }
        for (PeopleButton button : status.absentButtons()) {
            assertThat(button(button)).hasCount(0);
        }
        assertThat(waiting()).hasCount(status.waiting() ? 1 : 0);
        return this;
    }

    private Locator waiting() {
        return root.getByText("Waiting...");
    }

    private Locator button(PeopleButton button) {
        return root.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(button.label()).setExact(true));
    }
}
