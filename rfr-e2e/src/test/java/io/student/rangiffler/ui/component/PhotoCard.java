package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoCard {

    private final Locator root;
    private final Locator deleteItem;

    public PhotoCard(Page page, Locator root) {
        this.root = root;
        this.deleteItem = page.getByRole(AriaRole.MENUITEM, new Page.GetByRoleOptions().setName("Delete").setExact(true));
    }

    @Step("Click 'like'")
    public PhotoCard clickLike() {
        button("like").click();
        return this;
    }

    @Step("Open the photo actions")
    public PhotoCard openActions() {
        button("Photo actions").click();
        return this;
    }

    @Step("Delete the photo")
    public PhotoCard clickDelete() {
        openActions();
        deleteItem.click();
        assertThat(deleteItem).hasCount(0);
        return this;
    }

    @Step("Check that the photo is from {country}")
    public PhotoCard shouldHaveCountry(String country) {
        assertThat(root.getByText(country, new Locator.GetByTextOptions().setExact(true))).isVisible();
        return this;
    }

    @Step("Check that the photo has {likes} likes")
    public PhotoCard checkThatLikes(int likes) {
        String text = likes + (likes == 1 ? " like" : " likes");
        assertAll(
                "The photo card does not show '" + text + "' next to the like button",
                () -> assertThat(button("like")).isVisible(),
                () -> assertThat(root.getByText(text, new Locator.GetByTextOptions().setExact(true))).isVisible()
        );
        return this;
    }

    @Step("Check that the photo offers the actions")
    public PhotoCard shouldHaveActions() {
        assertThat(button("Photo actions")).isVisible();
        return this;
    }

    @Step("Check that the photo does not offer the actions")
    public PhotoCard shouldNotHaveActions() {
        assertThat(button("Photo actions")).hasCount(0);
        return this;
    }

    private Locator button(String name) {
        return root.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }
}
