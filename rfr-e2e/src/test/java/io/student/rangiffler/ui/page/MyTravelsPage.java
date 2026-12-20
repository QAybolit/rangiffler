package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.Header;
import io.student.rangiffler.ui.component.PhotoCard;
import io.student.rangiffler.ui.component.PhotoDialog;
import io.student.rangiffler.ui.component.Sidebar;

import org.junit.jupiter.api.function.Executable;

import java.util.Arrays;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class MyTravelsPage {

    public static final String URL = TestConfig.frontUrl() + "/my-travels";

    private static final Pattern VISITED = Pattern.compile("\\d+ countr(y|ies) visited");

    private final Page page;
    private final Header header;
    private final Sidebar sidebar;
    private final Locator photos;
    private final Locator visitedButton;
    private final Locator countryList;
    private final Locator addPhotoButton;
    private final Locator feed;
    private final Locator images;
    private final Locator withFriendsButton;
    private final Locator onlyMyTravelsButton;
    private final Locator resetFilterButton;

    public MyTravelsPage(Page page) {
        this.page = page;
        this.header = new Header(page);
        this.sidebar = new Sidebar(page);
        this.photos = page.getByRole(AriaRole.ARTICLE);
        this.visitedButton = page.getByRole(AriaRole.BUTTON).filter(new Locator.FilterOptions().setHasText(VISITED));
        this.countryList = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Photos per country").setExact(true));
        this.addPhotoButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add photo").setExact(true));
        this.feed = page.getByTestId("photo-feed");
        this.images = feed.locator("img");
        this.withFriendsButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("With friends").setExact(true));
        this.onlyMyTravelsButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Only my travels").setExact(true));
        this.resetFilterButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Reset country filter").setExact(true));
    }

    @Step("Open my travels page")
    public MyTravelsPage open() {
        page.navigate(URL);
        return this;
    }

    public Sidebar sidebar() {
        return sidebar;
    }

    public Header header() {
        return header;
    }

    public PhotoCard photo(String description) {
        return new PhotoCard(page, photos.filter(new Locator.FilterOptions().setHasText(description)));
    }

    @Step("Check that the feed lists exactly the photos {descriptions}")
    public MyTravelsPage shouldHavePhotos(String... descriptions) {
        assertAll(
                "The feed does not list exactly the photos " + Arrays.toString(descriptions),
                () -> assertThat(photos).hasCount(descriptions.length),
                () -> assertAll(
                        "The feed lacks the card of one of the photos " + Arrays.toString(descriptions),
                        Arrays.stream(descriptions).<Executable>map(
                                description -> () -> assertThat(photos.filter(new Locator.FilterOptions().setHasText(description))).hasCount(1)
                        )
                )
        );
        return this;
    }

    @Step("Check that the screenshot of the photos matches the baseline {name}")
    public MyTravelsPage checkThatPhotosScreenshot(String name) {
        assertAll(
                "The photo feed is not ready for a screenshot: it is busy or its images are not loaded",
                () -> assertThat(feed).not().hasAttribute("aria-busy", "true"),
                () -> assertThat(images).not().hasCount(0),
                () -> assertAll(
                        "An image of the photo feed is not loaded",
                        images.all().stream().<Executable>map(image -> () -> assertThat(image).hasJSProperty("complete", true))
                )
        );
        page.mouse().move(0, 0);
        new ScreenshotAssertions(BaselineStore.current())
                .assertMatches(name, feed.screenshot(new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
        return this;
    }

    @Step("Check that the feed does not list the photos {descriptions}")
    public MyTravelsPage shouldNotHavePhotos(String... descriptions) {
        assertAll(
                "The feed lists a photo that must be absent: " + Arrays.toString(descriptions),
                Arrays.stream(descriptions).<Executable>map(
                        description -> () -> assertThat(photos.filter(new Locator.FilterOptions().setHasText(description))).hasCount(0)
                )
        );
        return this;
    }

    @Step("Reload the page")
    public MyTravelsPage reload() {
        page.reload();
        return this;
    }

    @Step("Check that the feed is loaded and shows photos")
    public MyTravelsPage shouldBeLoaded() {
        assertAll(
                "The photo feed is not loaded: it is busy or shows no photos",
                () -> assertThat(feed).not().hasAttribute("aria-busy", "true"),
                () -> assertThat(photos).not().hasCount(0)
        );
        return this;
    }

    @Step("Check that the feed has {total} photos")
    public MyTravelsPage shouldHavePhotoCount(int total) {
        assertThat(photos).hasCount(total);
        return this;
    }

    @Step("Check that the notification '{notification}' is shown")
    public MyTravelsPage shouldHaveNotification(Notification notification) {
        assertThat(page.getByRole(AriaRole.ALERT).filter(new Locator.FilterOptions().setHasText(notification.text()))).isVisible();
        return this;
    }

    @Step("Show the travels with friends")
    public MyTravelsPage showWithFriends() {
        withFriendsButton.click();
        assertThat(withFriendsButton).hasAttribute("aria-pressed", "true");
        return this;
    }

    @Step("Show only my travels")
    public MyTravelsPage showOnlyMyTravels() {
        onlyMyTravelsButton.click();
        assertThat(onlyMyTravelsButton).hasAttribute("aria-pressed", "true");
        return this;
    }

    @Step("Click the counter of visited countries")
    public MyTravelsPage clickVisitedCountries() {
        visitedButton.click();
        return this;
    }

    @Step("Check the aria snapshot of the counter {label} and of the opened list of countries")
    public MyTravelsPage checkThatCountriesAriaSnapshot(String label) {
        assertAll(
                "The counter of visited countries or its list is not an expanded button with a dialog named Photos per country",
                () -> assertThat(visitedButton).matchesAriaSnapshot("""
                        - button "Photos per country" [expanded]: %s
                        """.formatted(label)),
                () -> assertThat(countryList).matchesAriaSnapshot("""
                        - dialog "Photos per country":
                          - heading "Photos per country" [level=6]
                          - list
                        """)
        );
        return this;
    }

    @Step("Click 'Add photo'")
    public PhotoDialog clickAddPhoto() {
        addPhotoButton.click();
        return new PhotoDialog(page);
    }

    @Step("Filter the feed by the country {country}")
    public MyTravelsPage filterByCountry(String country) {
        countryList.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(country).setExact(true)).click();
        return this;
    }

    @Step("Reset the country filter")
    public MyTravelsPage resetCountryFilter() {
        resetFilterButton.click();
        return this;
    }

    @Step("Check that {total} countries are visited")
    public MyTravelsPage shouldHaveCountriesVisited(int total) {
        assertThat(page.getByText(total + (total == 1 ? " country visited" : " countries visited"), new Page.GetByTextOptions().setExact(true))).isVisible();
        return this;
    }

    @Step("Check that the feed is filtered by the country {country}")
    public MyTravelsPage shouldHaveCountryFilter(String country) {
        assertThat(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Country filter: " + country).setExact(true))).isVisible();
        return this;
    }
}
