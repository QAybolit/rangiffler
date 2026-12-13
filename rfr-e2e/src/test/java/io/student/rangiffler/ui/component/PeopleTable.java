package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import org.junit.jupiter.api.function.Executable;

import java.util.Arrays;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeopleTable {

    private final Page page;
    private final Locator rows;
    private final Locator emptyState;
    private final Locator loader;

    public PeopleTable(Page page) {
        this.page = page;
        this.rows = page.getByTestId("people-row");
        this.emptyState = page.getByText("There are no users yet");
        this.loader = page.getByRole(AriaRole.PROGRESSBAR, new Page.GetByRoleOptions().setName("Loading people"));
    }

    @Step("Check that the table is loading")
    public PeopleTable shouldBeLoading() {
        assertAll(
                "The table does not show the loader instead of the empty-state text",
                () -> assertThat(loader).isVisible(),
                () -> assertThat(emptyState).hasCount(0)
        );
        return this;
    }

    @Step("Check that the table has finished loading")
    public PeopleTable shouldNotBeLoading() {
        assertThat(loader).hasCount(0);
        return this;
    }

    public PeopleRow row(String username) {
        return new PeopleRow(rowOf(username));
    }

    @Step("Check that the table lists exactly the users {usernames}")
    public PeopleTable shouldHaveUsers(String... usernames) {
        assertAll(
                "The table does not list exactly the users " + Arrays.toString(usernames),
                () -> assertThat(rows).hasCount(usernames.length),
                () -> assertAll(
                        "The table lacks the row of one of the users " + Arrays.toString(usernames),
                        Arrays.stream(usernames).<Executable>map(username -> () -> assertThat(rowOf(username)).hasCount(1))
                )
        );
        return this;
    }

    @Step("Check that the table does not list the users {usernames}")
    public PeopleTable shouldNotHaveUsers(String... usernames) {
        assertAll(
                "The table lists a user who must be absent: " + Arrays.toString(usernames),
                Arrays.stream(usernames).<Executable>map(username -> () -> assertThat(rowOf(username)).hasCount(0))
        );
        return this;
    }

    @Step("Check that the table is empty")
    public PeopleTable shouldBeEmpty() {
        assertAll(
                "The table is not empty: the empty-state text is missing or rows are shown",
                () -> assertThat(emptyState).isVisible(),
                () -> assertThat(rows).hasCount(0)
        );
        return this;
    }

    @Step("Проверить скриншот таблицы People по эталону {name}")
    public PeopleTable checkThatScreenshot(String name) {
        Locator table = page.getByRole(AriaRole.TABLE, new Page.GetByRoleOptions().setName("People"));
        Locator images = table.locator("img");
        assertAll(
                "The People table is not ready for a screenshot: it is loading, has no rows or its images are not loaded",
                () -> assertThat(loader).hasCount(0),
                () -> assertThat(table).isVisible(),
                () -> assertThat(table).not().hasAttribute("aria-busy", "true"),
                () -> assertAll(
                        "An image of the People table is not loaded",
                        images.all().stream().<Executable>map(image -> () -> assertThat(image).hasJSProperty("complete", true))
                )
        );
        page.mouse().move(0, 0);
        new ScreenshotAssertions(BaselineStore.current())
                .assertMatches(name, table.screenshot(new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
        return this;
    }

    private Locator rowOf(String username) {
        return rows.filter(new Locator.FilterOptions().setHas(page.getByText(username, new Page.GetByTextOptions().setExact(true))));
    }
}
