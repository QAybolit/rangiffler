package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.PeopleAction;
import org.junit.jupiter.api.function.Executable;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeopleRow {

    private final Locator root;

    public PeopleRow(Locator root) {
        this.root = root;
    }

    @Step("Click 'Add'")
    public PeopleRow clickAdd() {
        button(PeopleAction.ADD).click();
        assertThat(waiting()).isVisible();
        return this;
    }

    @Step("Click 'Accept'")
    public PeopleRow clickAccept() {
        button(PeopleAction.ACCEPT).click();
        assertThat(button(PeopleAction.ACCEPT)).hasCount(0);
        return this;
    }

    @Step("Click 'Decline'")
    public PeopleRow clickDecline() {
        button(PeopleAction.DECLINE).click();
        assertThat(button(PeopleAction.DECLINE)).hasCount(0);
        return this;
    }

    @Step("Click 'Cancel'")
    public PeopleRow clickCancel() {
        button(PeopleAction.CANCEL).click();
        assertThat(button(PeopleAction.CANCEL)).hasCount(0);
        return this;
    }

    @Step("Click 'Remove'")
    public PeopleRow clickRemove() {
        button(PeopleAction.REMOVE).click();
        assertThat(button(PeopleAction.REMOVE)).hasCount(0);
        return this;
    }

    @Step("Check that the row has the status {status}")
    public PeopleRow checkThatStatus(FriendStatus status) {
        assertAll(
                "The row of the person does not have the status " + status,
                () -> assertAll(
                        "The row of the person lacks the buttons that the status " + status + " requires",
                        status.buttons().stream().<Executable>map(button -> () -> assertThat(button(button)).isVisible())
                ),
                () -> assertAll(
                        "The row of the person shows buttons that the status " + status + " forbids",
                        status.absentButtons().stream().<Executable>map(button -> () -> assertThat(button(button)).hasCount(0))
                ),
                () -> assertThat(waiting()).hasCount(status.waiting() ? 1 : 0)
        );
        return this;
    }

    private Locator waiting() {
        return root.getByText("Waiting...");
    }

    private Locator button(PeopleAction button) {
        return root.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(button.label()).setExact(true));
    }
}
