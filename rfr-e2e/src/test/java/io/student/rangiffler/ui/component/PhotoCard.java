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

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoCard {

    private final Page page;
    private final Locator root;
    private final Locator deleteItem;

    public PhotoCard(Page page, Locator root) {
        this.page = page;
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

    @Step("Check that the screenshot of the photo matches the baseline {name}")
    public PhotoCard checkThatScreenshot(String name) {
        Locator images = root.locator("img");
        assertAll(
                "The photo card is not ready for a screenshot: it is busy or its images are not loaded",
                () -> assertThat(root).not().hasAttribute("aria-busy", "true"),
                () -> assertThat(images).not().hasCount(0),
                () -> assertAll(
                        "An image of the photo card is not loaded",
                        images.all().stream().<Executable>map(image -> () -> assertThat(image).hasJSProperty("complete", true))
                )
        );
        page.mouse().move(0, 0);
        new ScreenshotAssertions(BaselineStore.current())
                .assertMatches(name, root.screenshot(new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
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

    @Step("Check the aria snapshot of the photo: country {country}, description {description}, likes {likes}, liked {liked}, own {own}")
    public PhotoCard checkThatAriaSnapshot(String country, String description, int likes, boolean liked, boolean own) {
        assertThat(root).matchesAriaSnapshot("""
                - article "%1$s %2$s":
                  - /children: equal
                  - img "%2$s"
                  - text: "%1$s"
                %3$s  - paragraph: "%2$s"
                  - button "like" [pressed=%4$s]
                  - paragraph: "%5$d %6$s"
                """.formatted(
                escaped(country),
                escaped(description),
                own ? "  - button \"Photo actions\"\n" : "",
                liked,
                likes,
                likes == 1 ? "like" : "likes"
        ));
        return this;
    }

    private String escaped(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private Locator button(String name) {
        return root.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }
}
