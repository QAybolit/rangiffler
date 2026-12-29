package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.PeopleTable;
import io.student.rangiffler.ui.component.Snackbar;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class PeoplePage {

    public static final String URL = TestConfig.frontUrl() + "/people";

    private final Page page;
    private final Locator friendsTab;
    private final Locator allPeopleTab;
    private final Locator incomeInvitationsTab;
    private final Locator outcomeInvitationsTab;
    private final Locator searchInput;
    private final PeopleTable table;
    private final Locator tabpanel;
    private final Snackbar snackbar;
    private Locator selectedTab;

    public PeoplePage(Page page) {
        this.page = page;
        this.friendsTab = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Friends").setExact(true));
        this.allPeopleTab = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("All People").setExact(true));
        this.incomeInvitationsTab = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Income invitations").setExact(true));
        this.outcomeInvitationsTab = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Outcome invitations").setExact(true));
        this.searchInput = page.getByPlaceholder("Search people");
        this.table = new PeopleTable(page);
        this.tabpanel = page.getByRole(AriaRole.TABPANEL);
        this.snackbar = new Snackbar(page);
        this.selectedTab = friendsTab;
    }

    @Step("Open people page")
    public PeoplePage open() {
        page.navigate(URL);
        selectedTab = friendsTab;
        return this;
    }

    @Step("Open 'Friends' tab")
    public PeoplePage openFriends() {
        select(friendsTab);
        return this;
    }

    @Step("Open 'All People' tab")
    public PeoplePage openAllPeople() {
        select(allPeopleTab);
        return this;
    }

    @Step("Open 'Income invitations' tab")
    public PeoplePage openIncomeInvitations() {
        select(incomeInvitationsTab);
        return this;
    }

    @Step("Open 'Outcome invitations' tab")
    public PeoplePage openOutcomeInvitations() {
        select(outcomeInvitationsTab);
        return this;
    }

    @Step("Search people by '{username}'")
    public PeoplePage search(String username) {
        searchInput.fill(username);
        searchInput.press("Enter");
        return this;
    }

    @Step("Click 'Add' for '{username}'")
    public PeoplePage clickAdd(String username) {
        table.row(username).clickAdd();
        return this;
    }

    @Step("Click 'Accept' for '{username}'")
    public PeoplePage clickAccept(String username) {
        table.row(username).clickAccept();
        return this;
    }

    @Step("Click 'Decline' for '{username}'")
    public PeoplePage clickDecline(String username) {
        table.row(username).clickDecline();
        return this;
    }

    @Step("Click 'Cancel' for '{username}'")
    public PeoplePage clickCancel(String username) {
        table.row(username).clickCancel();
        return this;
    }

    @Step("Click 'Remove' for '{username}'")
    public PeoplePage clickRemove(String username) {
        table.row(username).clickRemove();
        return this;
    }

    @Step("Check that the table lists exactly the users {usernames}")
    public PeoplePage shouldHaveUsers(String... usernames) {
        table.shouldHaveUsers(usernames);
        return this;
    }

    @Step("Check that the table does not list the users {usernames}")
    public PeoplePage shouldNotHaveUsers(String... usernames) {
        table.shouldNotHaveUsers(usernames);
        return this;
    }

    @Step("Check that '{username}' has the status {status}")
    public PeoplePage shouldHaveStatus(String username, FriendStatus status) {
        table.row(username).checkThatStatus(status);
        return this;
    }

    @Step("Check the aria snapshot of the table row of {username}")
    public PeoplePage checkThatAriaSnapshot(String username, String firstname, String surname, String country, FriendStatus status) {
        table.row(username).checkThatAriaSnapshot(username, firstname, surname, country, status);
        return this;
    }

    @Step("Check the aria snapshot of the list item of {username}")
    public PeoplePage checkThatCompactAriaSnapshot(String username, String firstname, String surname, String country, FriendStatus status, boolean avatar) {
        table.row(username).checkThatCompactAriaSnapshot(username, firstname, surname, country, status, avatar);
        return this;
    }

    @Step("Check that the notification '{notification}' is shown")
    public PeoplePage shouldHaveNotification(Notification notification) {
        assertThat(page.getByRole(AriaRole.ALERT).filter(new Locator.FilterOptions().setHasText(notification.text()))).isVisible();
        return this;
    }

    @Step("Check that the notification with the server text '{text}' is shown")
    public PeoplePage shouldHaveNotification(String text) {
        snackbar.checkThatShown(text);
        return this;
    }

    @Step("Reload the page and open the same tab again")
    public PeoplePage reload() {
        page.reload();
        select(selectedTab);
        return this;
    }

    @Step("Check that the table is loading")
    public PeoplePage shouldBeLoading() {
        table.shouldBeLoading();
        return this;
    }

    @Step("Check that the table has finished loading")
    public PeoplePage shouldNotBeLoading() {
        table.shouldNotBeLoading();
        return this;
    }

    @Step("Check that the table is empty")
    public PeoplePage shouldBeEmpty() {
        table.shouldBeEmpty();
        return this;
    }

    private void select(Locator tab) {
        tab.click();
        assertThat(tab).hasAttribute("aria-selected", "true");
        selectedTab = tab;
    }

    @Step("Check the aria snapshot of the empty tab '{tabName}'")
    public PeoplePage checkThatTabsAriaSnapshot(String tabName) {
        assertThat(tabpanel).matchesAriaSnapshot(
                """
                        - tabpanel "%1$s":
                            - /children: deep-equal
                            - textbox "search people"
                            - button "search"
                            - paragraph: There are no users yet
                        """.formatted(tabName)
        );
        return this;
    }
}
